package com.chatbot.demo.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ChatService {

    private final WebClient webClient;
    private final RuleBasedService ruleBasedService;
    
    @Value("${spring.ai.ollama.base-url:http://localhost:11434}")
    private String ollamaBaseUrl;
    
    @Value("${spring.ai.ollama.chat.model:llama3.2}")
    private String model;
    
    // Store conversation history per session
    private final Map<String, StringBuilder> conversationHistory = new ConcurrentHashMap<>();
    
    // System prompt for the chatbot
    private static final String SYSTEM_PROMPT = """
        You are a helpful AI assistant. Be concise and friendly in your responses.
        If the user asks about weather or search, let them know you can help with those.
        """;

    public ChatService(WebClient.Builder webClientBuilder, RuleBasedService ruleBasedService) {
        this.webClient = webClientBuilder.build();
        this.ruleBasedService = ruleBasedService;
    }

    public Mono<String> processMessage(String message, String sessionId) {
        // First, check if rule-based service can handle the request
        return ruleBasedService.handleIntent(message, sessionId)
                .flatMap(ruleBasedResponse -> {
                    if (ruleBasedResponse != null && !ruleBasedResponse.isEmpty()) {
                        // Rule-based handler found a match
                        return Mono.just(ruleBasedResponse);
                    }
                    // No rule-based match - use LLM
                    return getLLMResponse(message, sessionId);
                });
    }

    private Mono<String> getLLMResponse(String message, String sessionId) {
        // Get or initialize conversation history
        StringBuilder history = conversationHistory.computeIfAbsent(
            sessionId, k -> new StringBuilder()
        );
        
        // Build the prompt with history
        String prompt = buildPrompt(message, history.toString());
        
        // Call Ollama API directly
        Map<String, Object> requestBody = Map.of(
            "model", model,
            "prompt", SYSTEM_PROMPT + "\n\nUser: " + prompt + "\nAssistant:",
            "stream", false
        );
        
        return webClient.post()
                .uri(ollamaBaseUrl + "/api/generate")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> {
                    String responseText = (String) response.get("response");
                    // Append to history
                    history.append("User: ").append(message).append("\n");
                    history.append("Assistant: ").append(responseText).append("\n");
                    
                    // Keep history manageable (last 10 exchanges)
                    String[] lines = history.toString().split("\n");
                    if (lines.length > 40) {
                        int start = lines.length - 40;
                        StringBuilder newHistory = new StringBuilder();
                        for (int i = start; i < lines.length; i++) {
                            newHistory.append(lines[i]).append("\n");
                        }
                        conversationHistory.put(sessionId, newHistory);
                    }
                    return responseText;
                })
                .onErrorResume(e -> Mono.just("I'm sorry, I'm having trouble connecting to the AI model. Please make sure Ollama is running locally. Error: " + e.getMessage()));
    }

    private String buildPrompt(String message, String history) {
        if (history.isEmpty()) {
            return message;
        }
        return "Previous conversation:\n" + history + "\n\nCurrent question: " + message;
    }

    public void clearHistory(String sessionId) {
        conversationHistory.remove(sessionId);
    }
}

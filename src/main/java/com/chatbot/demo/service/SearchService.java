package com.chatbot.demo.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.List;

@Service
public class SearchService {

    private final WebClient webClient;
    
    @Value("${chatbot.search.api-key}")
    private String apiKey;

    public SearchService(WebClient.Builder webClientBuilder) {
        // Using DuckDuckGo API (free, no key required) or custom search API
        this.webClient = webClientBuilder.baseUrl("https://api.duckduckgo.com").build();
    }

    public Mono<String> search(String query) {
        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/")
                        .queryParam("q", query)
                        .queryParam("format", "json")
                        .build())
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> {
                    String abstractText = (String) response.get("AbstractText");
                    if (abstractText != null && !abstractText.isEmpty()) {
                        // Return first 2 sentences or limited text
                        String[] sentences = abstractText.split("\\. ");
                        if (sentences.length > 1) {
                            return sentences[0] + ". " + sentences[1];
                        }
                        return abstractText;
                    }
                    // Fallback to related topics
                    List<Map> relatedTopics = (List<Map>) response.get("RelatedTopics");
                    if (relatedTopics != null && !relatedTopics.isEmpty()) {
                        StringBuilder results = new StringBuilder("Here are some results:\n");
                        for (int i = 0; i < Math.min(3, relatedTopics.size()); i++) {
                            Map topic = relatedTopics.get(i);
                            results.append("- ").append(topic.get("Text")).append("\n");
                        }
                        return results.toString();
                    }
                    return "No search results found for: " + query;
                })
                .onErrorResume(e -> Mono.just("Search failed: " + e.getMessage()));
    }
}

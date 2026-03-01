package com.chatbot.demo.controller;

import com.chatbot.demo.dto.ChatRequest;
import com.chatbot.demo.dto.ChatResponse;
import com.chatbot.demo.service.ChatService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public Mono<ResponseEntity<ChatResponse>> chat(@RequestBody ChatRequest request) {
        String sessionId = request.getSessionId() != null ? request.getSessionId() : "default";
        
        return chatService.processMessage(request.getMessage(), sessionId)
                .map(response -> {
                    ChatResponse chatResponse = new ChatResponse(response, detectIntent(request.getMessage()), sessionId);
                    return ResponseEntity.ok(chatResponse);
                });
    }

    @DeleteMapping("/session/{sessionId}")
    public ResponseEntity<Void> clearSession(@PathVariable String sessionId) {
        chatService.clearHistory(sessionId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Chatbot is running!");
    }

    private String detectIntent(String message) {
        String lowerMessage = message.toLowerCase();
        if (lowerMessage.contains("weather")) {
            return "weather";
        } else if (lowerMessage.contains("search") || lowerMessage.contains("find")) {
            return "search";
        } else {
            return "general";
        }
    }
}

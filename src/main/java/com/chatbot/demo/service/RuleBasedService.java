package com.chatbot.demo.service;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Service
public class RuleBasedService {

    private final WeatherService weatherService;
    private final SearchService searchService;
    
    // Pattern matching for intents
    private static final Pattern WEATHER_PATTERN = Pattern.compile(
        "(?i).*(weather|temperature|forecast|climate).*"
    );
    
    private static final Pattern SEARCH_PATTERN = Pattern.compile(
        "(?i).*(search|find|look up|google|web).*"
    );
    
    private static final Pattern CITY_EXTRACT_PATTERN = Pattern.compile(
        "(?i)(?:in|for|at|of)\\s+([a-zA-Z]+(?:\\s+[a-zA-Z]+)*)"
    );

    // Session context for multi-turn conversations
    private final Map<String, String> sessionContext = new ConcurrentHashMap<>();

    public RuleBasedService(WeatherService weatherService, SearchService searchService) {
        this.weatherService = weatherService;
        this.searchService = searchService;
    }

    public Mono<String> handleIntent(String message, String sessionId) {
        String lowerMessage = message.toLowerCase();
        
        // Check for weather intent
        if (isWeatherIntent(lowerMessage)) {
            return handleWeatherIntent(message, sessionId);
        }
        
        // Check for search intent
        if (isSearchIntent(lowerMessage)) {
            return handleSearchIntent(message);
        }
        
        // No rule-based match - return empty to trigger LLM
        return Mono.empty();
    }

    private boolean isWeatherIntent(String message) {
        return WEATHER_PATTERN.matcher(message).matches();
    }

    private boolean isSearchIntent(String message) {
        return SEARCH_PATTERN.matcher(message).matches();
    }

    private Mono<String> handleWeatherIntent(String message, String sessionId) {
        // Extract city from message
        String city = extractCity(message, sessionId);
        
        if (city != null) {
            // Save context for follow-up questions
            sessionContext.put(sessionId + "_last_city", city);
            return weatherService.getWeather(city);
        }
        
        return Mono.just("I need to know which city to check the weather for. Please specify a city name.");
    }

    private Mono<String> handleSearchIntent(String message) {
        // Extract search query
        String query = extractSearchQuery(message);
        
        if (query != null && !query.isEmpty()) {
            return searchService.search(query);
        }
        
        return Mono.just("What would you like me to search for?");
    }

    private String extractCity(String message, String sessionId) {
        // First check for explicit city mention
        var matcher = CITY_EXTRACT_PATTERN.matcher(message);
        if (matcher.find()) {
            return matcher.group(1);
        }
        
        // Check session context for previous city
        return sessionContext.get(sessionId + "_last_city");
    }

    private String extractSearchQuery(String message) {
        // Remove common search prefixes
        String query = message.toLowerCase()
                .replaceAll("(?i)(search|find|look up|google|web)\\s*", "")
                .trim();
        
        return query.isEmpty() ? null : query;
    }
}

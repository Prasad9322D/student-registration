package com.chatbot.demo.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

@Service
public class WeatherService {

    private final WebClient webClient;
    
    @Value("${chatbot.weather.api-key}")
    private String apiKey;

    public WeatherService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.baseUrl("https://api.openweathermap.org").build();
    }

    public Mono<String> getWeather(String city) {
        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/data/2.5/weather")
                        .queryParam("q", city)
                        .queryParam("appid", apiKey)
                        .queryParam("units", "metric")
                        .build())
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> {
                    Map main = (Map) response.get("main");
                    Map weather = ((java.util.List<Map>) response.get("weather")).get(0);
                    String temp = String.valueOf(main.get("temp"));
                    String description = (String) weather.get("description");
                    return String.format("The weather in %s is %s with temperature %s°C", 
                            city, description, temp);
                })
                .onErrorResume(e -> Mono.just("Sorry, I couldn't fetch the weather for " + city + ". " + e.getMessage()));
    }
}

package com.chatbot.demo.dto;

public class ChatResponse {
    private String response;
    private String intent;
    private String sessionId;

    public ChatResponse() {}

    public ChatResponse(String response, String intent, String sessionId) {
        this.response = response;
        this.intent = intent;
        this.sessionId = sessionId;
    }

    public String getResponse() {
        return response;
    }

    public void setResponse(String response) {
        this.response = response;
    }

    public String getIntent() {
        return intent;
    }

    public void setIntent(String intent) {
        this.intent = intent;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }
}

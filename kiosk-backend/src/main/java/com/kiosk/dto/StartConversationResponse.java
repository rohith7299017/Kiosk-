package com.kiosk.dto;

public class StartConversationResponse {

    private String sessionId;
    private String greeting;

    public StartConversationResponse() {
    }

    public StartConversationResponse(String sessionId, String greeting) {
        this.sessionId = sessionId;
        this.greeting = greeting;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getGreeting() {
        return greeting;
    }

    public void setGreeting(String greeting) {
        this.greeting = greeting;
    }
}

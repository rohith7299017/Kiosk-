package com.kiosk.dto;

public class EndConversationRequest {

    private String sessionId;

    public EndConversationRequest() {
    }

    public EndConversationRequest(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }
}

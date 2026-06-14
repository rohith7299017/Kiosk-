package com.kiosk.dto;

public class SendMessageRequest {

    private String sessionId;
    private String userText;
    private String serviceType;

    public SendMessageRequest() {
    }

    public SendMessageRequest(String sessionId, String userText, String serviceType) {
        this.sessionId = sessionId;
        this.userText = userText;
        this.serviceType = serviceType;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getUserText() {
        return userText;
    }

    public void setUserText(String userText) {
        this.userText = userText;
    }

    public String getServiceType() {
        return serviceType;
    }

    public void setServiceType(String serviceType) {
        this.serviceType = serviceType;
    }
}

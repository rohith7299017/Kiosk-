package com.kiosk.dto;

public class StartConversationRequest {

    private String accountNumber;
    private String serviceType;

    public StartConversationRequest() {
    }

    public StartConversationRequest(String accountNumber, String serviceType) {
        this.accountNumber = accountNumber;
        this.serviceType = serviceType;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public String getServiceType() {
        return serviceType;
    }

    public void setServiceType(String serviceType) {
        this.serviceType = serviceType;
    }
}

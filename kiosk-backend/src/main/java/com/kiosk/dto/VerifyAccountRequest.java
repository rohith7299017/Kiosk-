package com.kiosk.dto;

public class VerifyAccountRequest {

    private String accountNumber;

    public VerifyAccountRequest() {
    }

    public VerifyAccountRequest(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }
}

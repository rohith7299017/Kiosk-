package com.kiosk.dto;

public class VerifyAccountResponse {

    private boolean success;
    private String customerName;
    private String accountNumber;
    private String message;

    public VerifyAccountResponse() {
    }

    public VerifyAccountResponse(boolean success, String customerName, String accountNumber, String message) {
        this.success = success;
        this.customerName = customerName;
        this.accountNumber = accountNumber;
        this.message = message;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}

package com.kiosk.dto;

public class VerifyMpinRequest {

    private String accountNumber;
    private String mpin;

    public VerifyMpinRequest() {
    }

    public VerifyMpinRequest(String accountNumber, String mpin) {
        this.accountNumber = accountNumber;
        this.mpin = mpin;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public String getMpin() {
        return mpin;
    }

    public void setMpin(String mpin) {
        this.mpin = mpin;
    }
}

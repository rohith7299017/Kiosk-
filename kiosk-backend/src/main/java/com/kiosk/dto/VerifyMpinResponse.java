package com.kiosk.dto;

public class VerifyMpinResponse {

    private boolean success;
    private String message;
    private boolean locked;
    private int remainingAttempts;

    public VerifyMpinResponse() {
    }

    public VerifyMpinResponse(boolean success, String message, boolean locked, int remainingAttempts) {
        this.success = success;
        this.message = message;
        this.locked = locked;
        this.remainingAttempts = remainingAttempts;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public int getRemainingAttempts() {
        return remainingAttempts;
    }

    public void setRemainingAttempts(int remainingAttempts) {
        this.remainingAttempts = remainingAttempts;
    }
}

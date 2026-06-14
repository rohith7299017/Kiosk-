package com.kiosk.dto;

import java.util.List;
import java.util.Map;

public class SendMessageResponse {

    private String responseText;
    private boolean flowComplete;
    private List<Map<String, Object>> displayData;

    public SendMessageResponse() {
    }

    public SendMessageResponse(String responseText, boolean flowComplete) {
        this.responseText = responseText;
        this.flowComplete = flowComplete;
        this.displayData = null;
    }

    public SendMessageResponse(String responseText, boolean flowComplete, List<Map<String, Object>> displayData) {
        this.responseText = responseText;
        this.flowComplete = flowComplete;
        this.displayData = displayData;
    }

    public String getResponseText() {
        return responseText;
    }

    public void setResponseText(String responseText) {
        this.responseText = responseText;
    }

    public boolean isFlowComplete() {
        return flowComplete;
    }

    public void setFlowComplete(boolean flowComplete) {
        this.flowComplete = flowComplete;
    }

    public List<Map<String, Object>> getDisplayData() {
        return displayData;
    }

    public void setDisplayData(List<Map<String, Object>> displayData) {
        this.displayData = displayData;
    }
}

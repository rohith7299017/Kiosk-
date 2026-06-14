package com.kiosk.dto;

import java.util.Map;

public class LLMResponse {

    private String type;
    private String text;
    private LLMAction action;
    private boolean needsData;

    public LLMResponse() {
    }

    public LLMResponse(String type, String text, LLMAction action) {
        this.type = type;
        this.text = text;
        this.action = action;
        this.needsData = false;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public LLMAction getAction() {
        return action;
    }

    public void setAction(LLMAction action) {
        this.action = action;
    }

    public boolean isNeedsData() {
        return needsData;
    }

    public void setNeedsData(boolean needsData) {
        this.needsData = needsData;
    }

    public static class LLMAction {

        private String name;
        private Map<String, Object> params;

        public LLMAction() {
        }

        public LLMAction(String name, Map<String, Object> params) {
            this.name = name;
            this.params = params;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Map<String, Object> getParams() {
            return params;
        }

        public void setParams(Map<String, Object> params) {
            this.params = params;
        }
    }
}

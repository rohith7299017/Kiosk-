package com.kiosk.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

@Service
public class ClaudeService {

    private final String apiKey;
    private final String model;
    private final int maxTokens;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    private static final String CLAUDE_API_URL = "https://api.anthropic.com/v1/messages";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    public ClaudeService(
            @Value("${claude.api.key}") String apiKey,
            @Value("${claude.api.model}") String model,
            @Value("${claude.api.max-tokens}") int maxTokens) {
        this.apiKey = apiKey;
        this.model = model;
        this.maxTokens = maxTokens;
        this.objectMapper = new ObjectMapper();
        this.httpClient = HttpClient.newHttpClient();
    }

    /**
     * Send a completion request to Claude API with system prompt and message history.
     * Returns the raw text content from Claude's response.
     *
     * @param systemPrompt The system-level instructions for Claude
     * @param messages     List of message maps with "role" and "content" keys
     * @return The text content of Claude's response
     */
    public String complete(String systemPrompt, List<Map<String, String>> messages) {
        try {
            ObjectNode requestBody = objectMapper.createObjectNode();
            requestBody.put("model", model);
            requestBody.put("max_tokens", maxTokens);
            requestBody.put("system", systemPrompt);

            ArrayNode messagesArray = objectMapper.createArrayNode();
            for (Map<String, String> message : messages) {
                ObjectNode messageNode = objectMapper.createObjectNode();
                messageNode.put("role", message.get("role"));
                messageNode.put("content", message.get("content"));
                messagesArray.add(messageNode);
            }
            requestBody.set("messages", messagesArray);

            String requestJson = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(CLAUDE_API_URL))
                    .header("Content-Type", "application/json")
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", ANTHROPIC_VERSION)
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                System.err.println("Claude API error: " + response.statusCode() + " - " + response.body());
                return null;
            }

            JsonNode responseJson = objectMapper.readTree(response.body());
            JsonNode contentArray = responseJson.get("content");

            if (contentArray != null && contentArray.isArray() && !contentArray.isEmpty()) {
                return contentArray.get(0).get("text").asText();
            }

            return null;
        } catch (Exception e) {
            System.err.println("Error calling Claude API: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}

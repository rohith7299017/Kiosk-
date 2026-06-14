package com.kiosk.controller;

import com.kiosk.dto.EndConversationRequest;
import com.kiosk.dto.SendMessageRequest;
import com.kiosk.dto.SendMessageResponse;
import com.kiosk.dto.StartConversationRequest;
import com.kiosk.dto.StartConversationResponse;
import com.kiosk.service.ConversationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/conversation")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @PostMapping("/start")
    public ResponseEntity<StartConversationResponse> startConversation(
            @RequestBody StartConversationRequest request) {
        String sessionId = conversationService.createSession(
                request.getAccountNumber(), request.getServiceType());

        String greeting = buildGreeting(request.getServiceType());

        return ResponseEntity.ok(new StartConversationResponse(sessionId, greeting));
    }

    @PostMapping("/message")
    public ResponseEntity<SendMessageResponse> sendMessage(@RequestBody SendMessageRequest request) {
        Map<String, Object> result = conversationService.sendToLLM(
                request.getSessionId(), request.getUserText());

        String responseText = (String) result.get("responseText");
        boolean flowComplete = (boolean) result.get("flowComplete");

        @SuppressWarnings("unchecked")
        java.util.List<java.util.Map<String, Object>> displayData =
                (java.util.List<java.util.Map<String, Object>>) result.get("displayData");

        return ResponseEntity.ok(new SendMessageResponse(responseText, flowComplete, displayData));
    }

    @PostMapping("/end")
    public ResponseEntity<Map<String, String>> endConversation(@RequestBody EndConversationRequest request) {
        conversationService.endSession(request.getSessionId());
        return ResponseEntity.ok(Map.of("status", "ended", "message", "Session ended successfully."));
    }

    private String buildGreeting(String serviceType) {
        switch (serviceType) {
            case "BALANCE_INQUIRY":
                return "I will help you check your account balance. Let me fetch that for you.";
            case "MINI_STATEMENT":
                return "I will show you your recent transactions. Let me fetch that for you.";
            case "CHEQUE_BOOK_REQUEST":
                return "I can help you request a new cheque book. Would you like me to proceed?";
            case "KYC_UPDATE":
                return "I can help you update your KYC details. What would you like to update? You can update your phone number, address, or Aadhaar details.";
            case "LOAN_APPLICATION":
                return "I can help you apply for a loan. What type of loan are you looking for? We offer Personal, Home, Agriculture, and Education loans.";
            case "FD_ENROLLMENT":
                return "I can help you open a Fixed Deposit. How much would you like to deposit and for how long?";
            case "RD_ENROLLMENT":
                return "I can help you start a Recurring Deposit. How much would you like to deposit every month and for how long?";
            case "NEW_CUSTOMER_REGISTRATION":
                return "I can help you register as a new customer. Let me gather some information from you.";
            default:
                return "How can I help you today?";
        }
    }
}

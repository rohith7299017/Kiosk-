package com.kiosk.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kiosk.dto.LLMResponse;
import com.kiosk.entity.Account;
import com.kiosk.entity.ConversationSession;
import com.kiosk.entity.Customer;
import com.kiosk.entity.Transaction;
import com.kiosk.repository.AccountRepository;
import com.kiosk.repository.ConversationSessionRepository;
import com.kiosk.repository.CustomerRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ConversationService {

    private final ConversationSessionRepository sessionRepository;
    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final ClaudeService claudeService;
    private final BankService bankService;
    private final TransactionService transactionService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final NumberFormat CURRENCY_FORMAT = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));

    private static final Set<String> DATA_FETCH_ACTIONS = Set.of(
            "FETCH_BALANCE", "FETCH_TRANSACTIONS", "SEND_SMS_STATEMENT", "SEND_EMAIL_STATEMENT"
    );

    public ConversationService(ConversationSessionRepository sessionRepository,
                               AccountRepository accountRepository,
                               CustomerRepository customerRepository,
                               ClaudeService claudeService,
                               BankService bankService,
                               TransactionService transactionService,
                               NotificationService notificationService) {
        this.sessionRepository = sessionRepository;
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
        this.claudeService = claudeService;
        this.bankService = bankService;
        this.transactionService = transactionService;
        this.notificationService = notificationService;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Create a new conversation session and return its UUID.
     */
    public String createSession(String accountNumber, String serviceType) {
        String sessionId = UUID.randomUUID().toString();
        ConversationSession session = new ConversationSession(sessionId, accountNumber, serviceType);
        sessionRepository.save(session);
        return sessionId;
    }

    /**
     * Add a message to the conversation history stored in the session.
     */
    public void addMessage(String sessionId, String role, String text) {
        ConversationSession session = sessionRepository.findBySessionId(sessionId).orElse(null);
        if (session == null) {
            return;
        }

        List<Map<String, String>> history = parseHistory(session.getConversationHistory());
        Map<String, String> message = new HashMap<>();
        message.put("role", role);
        message.put("content", text);
        history.add(message);

        session.setConversationHistory(serializeHistory(history));
        session.setUpdatedAt(LocalDateTime.now());
        sessionRepository.save(session);
    }

    /**
     * Get the full conversation history for a session.
     */
    public List<Map<String, String>> getHistory(String sessionId) {
        ConversationSession session = sessionRepository.findBySessionId(sessionId).orElse(null);
        if (session == null) {
            return new ArrayList<>();
        }
        return parseHistory(session.getConversationHistory());
    }

    /**
     * Core orchestration method with the two-step Claude pattern.
     *
     * Step 1: Send user text to Claude → get JSON response
     * Step 2: If response has needsData=true + data-fetch action:
     *         - Fetch data from DB
     *         - Inject DATA_RESULT into history
     *         - Make SECOND Claude call
     *         - Return Claude's second response to React
     *
     * For non-data actions (like existing BankService actions), falls back to
     * the original single-step pattern.
     */
    public Map<String, Object> sendToLLM(String sessionId, String userText) {
        ConversationSession session = sessionRepository.findBySessionId(sessionId).orElse(null);
        if (session == null) {
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("responseText", "Session not found. Please start over.");
            errorResult.put("flowComplete", true);
            return errorResult;
        }

        addMessage(sessionId, "user", userText);

        String systemPrompt = buildSystemPrompt(session.getServiceType(), session.getAccountNumber());
        List<Map<String, String>> history = getHistory(sessionId);

        String claudeResponse = claudeService.complete(systemPrompt, history);

        Map<String, Object> result = new HashMap<>();

        if (claudeResponse == null) {
            String fallbackText = "I'm sorry, I'm having trouble processing your request right now. Please try again.";
            addMessage(sessionId, "assistant", fallbackText);
            result.put("responseText", fallbackText);
            result.put("flowComplete", false);
            return result;
        }

        try {
            LLMResponse llmResponse = parseLLMResponse(claudeResponse);

            // TWO-STEP PATTERN: Claude needs data before composing its final response
            if (llmResponse.isNeedsData()
                    && llmResponse.getAction() != null
                    && DATA_FETCH_ACTIONS.contains(llmResponse.getAction().getName())) {

                return handleTwoStepDataFetch(sessionId, session, systemPrompt, llmResponse);
            }

            // FLOW COMPLETION: Claude has decided the flow is done
            if ("action".equals(llmResponse.getType()) && llmResponse.getAction() != null) {
                String actionName = llmResponse.getAction().getName();

                if ("FLOW_COMPLETE".equals(actionName)) {
                    addMessage(sessionId, "assistant", llmResponse.getText());
                    result.put("responseText", llmResponse.getText());
                    result.put("flowComplete", true);

                    session.setStatus("COMPLETED");
                    session.setUpdatedAt(LocalDateTime.now());
                    sessionRepository.save(session);
                    return result;
                }

                if ("RESTART_FLOW".equals(actionName)) {
                    addMessage(sessionId, "assistant", llmResponse.getText());
                    result.put("responseText", llmResponse.getText());
                    result.put("flowComplete", true);
                    result.put("restart", true);

                    session.setStatus("RESTARTED");
                    session.setUpdatedAt(LocalDateTime.now());
                    sessionRepository.save(session);
                    return result;
                }

                // LEGACY SINGLE-STEP: existing action pattern (cheque book, KYC, loan, FD, RD)
                String actionResult = bankService.executeAction(
                        actionName,
                        llmResponse.getAction().getParams(),
                        session.getAccountNumber());

                String fullResponse = llmResponse.getText() != null && !llmResponse.getText().isEmpty()
                        ? llmResponse.getText() + " " + actionResult
                        : actionResult;

                addMessage(sessionId, "assistant", fullResponse);
                result.put("responseText", fullResponse);
                result.put("flowComplete", true);

                session.setStatus("COMPLETED");
                session.setUpdatedAt(LocalDateTime.now());
                sessionRepository.save(session);
            } else {
                // QUESTION: Claude is asking the user for more information
                addMessage(sessionId, "assistant", llmResponse.getText());
                result.put("responseText", llmResponse.getText());
                result.put("flowComplete", false);
            }
        } catch (Exception e) {
            // If Claude returns plain text instead of JSON, treat it as a question
            addMessage(sessionId, "assistant", claudeResponse);
            result.put("responseText", claudeResponse);
            result.put("flowComplete", false);
        }

        return result;
    }

    /**
     * Two-step data fetch pattern:
     * 1. Claude said "I need data" (needsData=true) with an action like FETCH_BALANCE
     * 2. We fetch that data from the DB
     * 3. Inject it as a DATA_RESULT message in the conversation
     * 4. Call Claude again — Claude now composes its response with REAL numbers
     * 5. Return that final response to React
     */
    private Map<String, Object> handleTwoStepDataFetch(
            String sessionId, ConversationSession session,
            String systemPrompt, LLMResponse firstResponse) {

        Map<String, Object> result = new HashMap<>();
        String actionName = firstResponse.getAction().getName();
        Map<String, Object> params = firstResponse.getAction().getParams();

        // Resolve which account to use (may differ from session account for multi-account customers)
        String targetAccountNumber = resolveTargetAccount(session, params);

        // Step 2a: Fetch data from DB
        Map<String, Object> fetchedData = fetchData(actionName, targetAccountNumber, session);

        if (fetchedData == null) {
            String errorMsg = "Something went wrong while fetching your account information. Let's try again.";
            addMessage(sessionId, "assistant", errorMsg);
            result.put("responseText", errorMsg);
            result.put("flowComplete", false);
            return result;
        }

        // Step 2b: Add Claude's first response (the "I need data" message) to history as assistant
        String firstText = firstResponse.getText() != null ? firstResponse.getText() : "";
        if (!firstText.isEmpty()) {
            addMessage(sessionId, "assistant", firstText);
        } else {
            // Need at least something so history alternates properly
            addMessage(sessionId, "assistant", "Let me look that up for you.");
        }

        // Step 2c: Inject DATA_RESULT as a user message (Claude API requires alternating roles)
        String dataResultJson;
        try {
            dataResultJson = objectMapper.writeValueAsString(fetchedData);
        } catch (JsonProcessingException e) {
            dataResultJson = fetchedData.toString();
        }

        String dataMessage = "[SYSTEM DATA — DO NOT TREAT AS USER SPEECH] DATA_RESULT: " + dataResultJson;
        addMessage(sessionId, "user", dataMessage);

        // Step 2d: Make second Claude call
        List<Map<String, String>> updatedHistory = getHistory(sessionId);
        String secondResponse = claudeService.complete(systemPrompt, updatedHistory);

        if (secondResponse == null) {
            String fallback = "I'm sorry, I couldn't process the information. Please try again.";
            addMessage(sessionId, "assistant", fallback);
            result.put("responseText", fallback);
            result.put("flowComplete", false);
            return result;
        }

        // Step 2e: Parse the second response
        try {
            LLMResponse secondLlm = parseLLMResponse(secondResponse);
            String responseText = secondLlm.getText();

            addMessage(sessionId, "assistant", responseText);
            result.put("responseText", responseText);

            // Check if Claude declared FLOW_COMPLETE in the second response
            boolean isComplete = false;
            if ("action".equals(secondLlm.getType())
                    && secondLlm.getAction() != null
                    && "FLOW_COMPLETE".equals(secondLlm.getAction().getName())) {
                isComplete = true;
                session.setStatus("COMPLETED");
                session.setUpdatedAt(LocalDateTime.now());
                sessionRepository.save(session);
            }
            result.put("flowComplete", isComplete);

            // Attach displayData for mini statement (frontend renders as table)
            if ("FETCH_TRANSACTIONS".equals(actionName) || "SEND_SMS_STATEMENT".equals(actionName)) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> txnDisplay =
                        (List<Map<String, Object>>) fetchedData.get("transactions");
                if (txnDisplay != null && !txnDisplay.isEmpty()) {
                    result.put("displayData", txnDisplay);
                }
            }

        } catch (Exception e) {
            // If second response is plain text
            addMessage(sessionId, "assistant", secondResponse);
            result.put("responseText", secondResponse);
            result.put("flowComplete", false);
        }

        return result;
    }

    /**
     * Resolve the target account number for multi-account customers.
     * Claude may specify an account_number or account_type in params.
     */
    private String resolveTargetAccount(ConversationSession session, Map<String, Object> params) {
        if (params == null) {
            return session.getAccountNumber();
        }

        // If Claude specified an exact account number
        String specifiedAccount = (String) params.get("account_number");
        if (specifiedAccount != null && !specifiedAccount.isEmpty()) {
            // Verify it belongs to this customer
            Account sessionAccount = accountRepository.findByAccountNumber(session.getAccountNumber()).orElse(null);
            if (sessionAccount != null) {
                List<Account> customerAccounts = accountRepository.findByCustomerId(sessionAccount.getCustomerId());
                for (Account acc : customerAccounts) {
                    if (acc.getAccountNumber().equals(specifiedAccount)
                            || acc.getAccountNumber().endsWith(specifiedAccount)) {
                        return acc.getAccountNumber();
                    }
                }
            }
        }

        // If Claude specified account type
        String specifiedType = (String) params.get("account_type");
        if (specifiedType != null && !specifiedType.isEmpty()) {
            Account sessionAccount = accountRepository.findByAccountNumber(session.getAccountNumber()).orElse(null);
            if (sessionAccount != null) {
                List<Account> customerAccounts = accountRepository.findByCustomerId(sessionAccount.getCustomerId());
                for (Account acc : customerAccounts) {
                    if (acc.getAccountType().equalsIgnoreCase(specifiedType)) {
                        return acc.getAccountNumber();
                    }
                }
            }
        }

        return session.getAccountNumber();
    }

    /**
     * Fetch data from the database based on the action type.
     * Returns a map that will be serialized as DATA_RESULT JSON for Claude.
     */
    private Map<String, Object> fetchData(String actionName, String accountNumber, ConversationSession session) {
        Map<String, Object> data = new LinkedHashMap<>();

        switch (actionName) {
            case "FETCH_BALANCE": {
                Account account = accountRepository.findByAccountNumber(accountNumber).orElse(null);
                if (account == null) {
                    data.put("error", "Account not found");
                    return data;
                }
                data.put("account_number", account.getAccountNumber());
                data.put("account_type", account.getAccountType());
                data.put("balance", account.getBalance());

                BigDecimal balance = account.getBalance();
                long rupees = balance.longValue();
                int paise = balance.subtract(BigDecimal.valueOf(rupees)).multiply(BigDecimal.valueOf(100)).intValue();
                data.put("balance_rupees", rupees);
                data.put("balance_paise", paise);
                data.put("balance_formatted", CURRENCY_FORMAT.format(balance));
                return data;
            }

            case "FETCH_TRANSACTIONS": {
                List<Transaction> transactions = transactionService.getRecentTransactions(accountNumber, 5);
                Account account = accountRepository.findByAccountNumber(accountNumber).orElse(null);

                data.put("account_number", accountNumber);
                data.put("account_type", account != null ? account.getAccountType() : "UNKNOWN");
                data.put("transaction_count", transactions.size());

                List<Map<String, Object>> txnList = new ArrayList<>();
                for (int i = 0; i < transactions.size(); i++) {
                    Transaction txn = transactions.get(i);
                    Map<String, Object> txnMap = new LinkedHashMap<>();
                    txnMap.put("number", i + 1);
                    txnMap.put("date", txn.getTransactionDate() != null
                            ? txn.getTransactionDate().format(DATE_FORMAT) : "N/A");
                    txnMap.put("type", txn.getType());
                    txnMap.put("description", txn.getDescription());
                    txnMap.put("amount", txn.getAmount());
                    txnMap.put("amount_formatted", CURRENCY_FORMAT.format(txn.getAmount()));
                    txnMap.put("balance_after", txn.getBalanceAfter());
                    txnMap.put("balance_after_formatted", CURRENCY_FORMAT.format(txn.getBalanceAfter()));
                    txnList.add(txnMap);
                }
                data.put("transactions", txnList);
                return data;
            }

            case "SEND_SMS_STATEMENT": {
                List<Transaction> transactions = transactionService.getRecentTransactions(accountNumber, 5);
                Account account = accountRepository.findByAccountNumber(accountNumber).orElse(null);

                if (account != null) {
                    Customer customer = customerRepository.findByCustomerId(account.getCustomerId()).orElse(null);
                    if (customer != null) {
                        notificationService.sendSmsStatement(customer.getPhone(), transactions);
                        data.put("sms_sent", true);
                        data.put("phone_last_4", customer.getPhone().length() >= 4
                                ? customer.getPhone().substring(customer.getPhone().length() - 4)
                                : customer.getPhone());
                    }
                }

                data.put("transaction_count", transactions.size());
                // Also include transactions for displayData
                List<Map<String, Object>> txnList = new ArrayList<>();
                for (int i = 0; i < transactions.size(); i++) {
                    Transaction txn = transactions.get(i);
                    Map<String, Object> txnMap = new LinkedHashMap<>();
                    txnMap.put("number", i + 1);
                    txnMap.put("date", txn.getTransactionDate() != null
                            ? txn.getTransactionDate().format(DATE_FORMAT) : "N/A");
                    txnMap.put("type", txn.getType());
                    txnMap.put("description", txn.getDescription());
                    txnMap.put("amount", txn.getAmount());
                    txnMap.put("amount_formatted", CURRENCY_FORMAT.format(txn.getAmount()));
                    txnMap.put("balance_after", txn.getBalanceAfter());
                    txnMap.put("balance_after_formatted", CURRENCY_FORMAT.format(txn.getBalanceAfter()));
                    txnList.add(txnMap);
                }
                data.put("transactions", txnList);
                return data;
            }

            case "SEND_EMAIL_STATEMENT": {
                List<Transaction> transactions = transactionService.getRecentTransactions(accountNumber, 5);
                Account account = accountRepository.findByAccountNumber(accountNumber).orElse(null);

                if (account != null) {
                    Customer customer = customerRepository.findByCustomerId(account.getCustomerId()).orElse(null);
                    if (customer != null) {
                        // Use a simulated email based on customer name
                        String email = customer.getName().toLowerCase().replaceAll("\\s+", ".") + "@email.com";
                        notificationService.sendEmailStatement(email, transactions);
                        data.put("email_sent", true);
                        data.put("email_address", email);
                    }
                }

                data.put("transaction_count", transactions.size());
                return data;
            }

            default:
                return null;
        }
    }

    /**
     * End a conversation session by marking it as completed or cancelled.
     */
    public void endSession(String sessionId) {
        ConversationSession session = sessionRepository.findBySessionId(sessionId).orElse(null);
        if (session != null) {
            session.setStatus("CANCELLED");
            session.setUpdatedAt(LocalDateTime.now());
            sessionRepository.save(session);
        }
    }

    /**
     * Build a system prompt tailored to the service type. This tells Claude its role,
     * the customer context, and the expected JSON response format.
     *
     * For BALANCE_INQUIRY and MINI_STATEMENT, includes all customer accounts
     * so Claude can handle multi-account selection.
     */
    private String buildSystemPrompt(String serviceType, String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber).orElse(null);
        Customer customer = null;
        List<Account> allAccounts = new ArrayList<>();

        if (account != null) {
            customer = customerRepository.findByCustomerId(account.getCustomerId()).orElse(null);
            allAccounts = accountRepository.findByCustomerId(account.getCustomerId());
        }

        String customerContext = "";
        if (customer != null && account != null) {
            StringBuilder ctx = new StringBuilder();
            ctx.append("Customer Name: ").append(customer.getName());
            ctx.append("\nPrimary Account Number: ").append(accountNumber);
            ctx.append("\nPrimary Account Type: ").append(account.getAccountType());
            ctx.append("\nCustomer Phone: ").append(customer.getPhone());
            ctx.append("\nCustomer Language Preference: ").append(customer.getLanguage());
            ctx.append("\nTotal Accounts: ").append(allAccounts.size());

            if (allAccounts.size() > 1) {
                ctx.append("\n\nALL CUSTOMER ACCOUNTS:");
                for (Account acc : allAccounts) {
                    String last4 = acc.getAccountNumber().length() >= 4
                            ? acc.getAccountNumber().substring(acc.getAccountNumber().length() - 4)
                            : acc.getAccountNumber();
                    ctx.append("\n- ").append(acc.getAccountType())
                            .append(" account ending in ").append(last4)
                            .append(" (full: ").append(acc.getAccountNumber()).append(")");
                }
            }
            customerContext = ctx.toString();
        }

        if ("BALANCE_INQUIRY".equals(serviceType)) {
            return buildBalanceInquiryPrompt(customerContext, allAccounts.size());
        } else if ("MINI_STATEMENT".equals(serviceType)) {
            return buildMiniStatementPrompt(customerContext, allAccounts.size());
        } else {
            return buildGenericPrompt(customerContext, serviceType);
        }
    }

    private String buildBalanceInquiryPrompt(String customerContext, int accountCount) {
        return """
                You are a helpful banking assistant at a rural bank kiosk in India. You help illiterate customers \
                through voice conversation. Be patient, clear, and use simple language.

                CUSTOMER INFORMATION:
                %s

                CURRENT SERVICE: BALANCE_INQUIRY

                YOUR TASK:
                Help the customer check their account balance.

                CONVERSATION RULES:
                1. If the customer has ONLY ONE account, skip account selection — immediately declare FETCH_BALANCE.
                2. If the customer has MULTIPLE accounts, ask which account they want to check by listing the account \
                   types and last 4 digits. Wait for their answer before declaring FETCH_BALANCE.
                3. After you receive DATA_RESULT with the balance, speak the balance in this exact format: \
                   "Your [account type] account balance as of today is [amount] rupees and [paise] paise."
                4. After speaking the balance, ALWAYS ask: "Do you need anything else?"
                5. If user says no → declare action FLOW_COMPLETE
                6. If user says yes or asks for something else → declare action FLOW_COMPLETE (the system will return them to the menu)

                NUMBER OF ACCOUNTS: %d

                MID-FLOW REDIRECT:
                If the user asks about a different service while in the middle of balance inquiry, \
                ask: "You're currently checking your balance. Do you want to switch to [what they asked] instead?" \
                Only switch after explicit "yes" — then declare RESTART_FLOW.

                DATA_RESULT HANDLING:
                When you see a message starting with "[SYSTEM DATA" containing DATA_RESULT, this is real account data \
                from the bank database. Use ONLY these numbers in your response. NEVER make up or guess any amounts.

                RESPONSE FORMAT — ALWAYS respond with this exact JSON:
                {
                  "type": "question" or "action",
                  "text": "what to say to the user",
                  "needsData": true or false,
                  "action": null or { "name": "ACTION_NAME", "params": { } }
                }

                AVAILABLE ACTIONS:
                - FETCH_BALANCE: params: { "account_number": "full account number" } — set needsData=true
                - FLOW_COMPLETE: no params needed — set needsData=false
                - RESTART_FLOW: no params needed — set needsData=false

                If type is "question", you are asking the user for more information. Set needsData=false.
                If type is "action" with FETCH_BALANCE, set needsData=true.
                If type is "action" with FLOW_COMPLETE or RESTART_FLOW, set needsData=false.

                IMPORTANT: Respond ONLY with the JSON object. No other text.
                """.formatted(customerContext, accountCount);
    }

    private String buildMiniStatementPrompt(String customerContext, int accountCount) {
        return """
                You are a helpful banking assistant at a rural bank kiosk in India. You help illiterate customers \
                through voice conversation. Be patient, clear, and use simple language.

                CUSTOMER INFORMATION:
                %s

                CURRENT SERVICE: MINI_STATEMENT

                YOUR TASK:
                Help the customer view their recent transactions (mini statement).

                CONVERSATION RULES:
                1. If the customer has ONLY ONE account, skip account selection.
                2. If the customer has MULTIPLE accounts, ask which account. Wait for answer.
                3. Once account is identified, ask: "Would you like me to read out your last 5 transactions, \
                   or send them to your registered mobile number as an SMS?"
                4. If user chooses READ → declare action FETCH_TRANSACTIONS with needsData=true
                5. If user chooses SMS → declare action SEND_SMS_STATEMENT with needsData=true
                6. After you receive DATA_RESULT with transactions:
                   - If READ: read each transaction ONE AT A TIME in this format: \
                     "[Number]. [Date] — [description] — [amount] rupees. Balance after: [balance_after] rupees."
                   - If SMS: respond: "I've sent your last [count] transactions to your registered mobile \
                     number ending in [last 4 digits]. Do you need anything else?"
                7. After reading all transactions or confirming SMS, ask: "Do you need anything else?"
                8. If user says no → declare FLOW_COMPLETE
                9. If user says yes → declare FLOW_COMPLETE (system returns to menu)

                NUMBER OF ACCOUNTS: %d

                EDGE CASES:
                - If DATA_RESULT shows transaction_count is 0: respond "There are no recent transactions on this account."
                - If user asks for more than 5 or a date range: respond "I can only show your last 5 transactions \
                  here. For a full statement, I can send it to your registered email. Would you like that?" \
                  If yes → declare SEND_EMAIL_STATEMENT with needsData=true.

                MID-FLOW REDIRECT:
                If the user asks about a different service, ask to confirm before switching. \
                Only switch after explicit "yes" — then declare RESTART_FLOW.

                DATA_RESULT HANDLING:
                When you see a message starting with "[SYSTEM DATA" containing DATA_RESULT, this is real data \
                from the bank database. Use ONLY these numbers. NEVER make up amounts or dates.

                RESPONSE FORMAT — ALWAYS respond with this exact JSON:
                {
                  "type": "question" or "action",
                  "text": "what to say to the user",
                  "needsData": true or false,
                  "action": null or { "name": "ACTION_NAME", "params": { } }
                }

                AVAILABLE ACTIONS:
                - FETCH_TRANSACTIONS: params: { "account_number": "full account number" } — set needsData=true
                - SEND_SMS_STATEMENT: params: { "account_number": "full account number" } — set needsData=true
                - SEND_EMAIL_STATEMENT: params: { "account_number": "full account number" } — set needsData=true
                - FLOW_COMPLETE: no params — set needsData=false
                - RESTART_FLOW: no params — set needsData=false

                IMPORTANT: Respond ONLY with the JSON object. No other text.
                """.formatted(customerContext, accountCount);
    }

    private String buildGenericPrompt(String customerContext, String serviceType) {
        return """
                You are a helpful banking assistant at a rural bank kiosk. You are helping an illiterate customer \
                with their banking needs through voice conversation. Be patient, clear, and use simple language.

                CUSTOMER INFORMATION:
                %s

                CURRENT SERVICE: %s

                YOUR TASK:
                - Help the customer complete their %s request
                - Ask clarifying questions one at a time if you need more information
                - Keep responses short and simple — they will be spoken aloud
                - Be respectful and reassuring

                YOU MUST ALWAYS RESPOND IN THIS EXACT JSON FORMAT:
                {
                  "type": "question" or "action",
                  "text": "what to say to the user",
                  "needsData": false,
                  "action": null or { "name": "ACTION_NAME", "params": { } }
                }

                AVAILABLE ACTIONS:
                - GET_BALANCE: No params needed
                - GET_MINI_STATEMENT: No params needed
                - REQUEST_CHEQUE_BOOK: No params needed
                - UPDATE_KYC: params: { "field": "phone/address/aadhaar", "value": "new value" }
                - APPLY_LOAN: params: { "loanType": "Personal/Home/Agriculture/Education", "amount": number, "purpose": "text" }
                - ENROLL_FD: params: { "amount": number, "tenure": "text" }
                - ENROLL_RD: params: { "monthlyAmount": number, "tenure": "text" }

                If type is "question", you are asking the user for more information.
                If type is "action", you have enough information to execute the banking operation.

                IMPORTANT: Respond ONLY with the JSON object. No other text before or after it.
                """.formatted(customerContext, serviceType, serviceType);
    }

    /**
     * Parse Claude's JSON response into an LLMResponse object.
     */
    private LLMResponse parseLLMResponse(String responseText) throws JsonProcessingException {
        String cleaned = responseText.trim();
        // Handle case where response might be wrapped in markdown code blocks
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        }
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }
        cleaned = cleaned.trim();

        return objectMapper.readValue(cleaned, LLMResponse.class);
    }

    private List<Map<String, String>> parseHistory(String json) {
        try {
            if (json == null || json.isEmpty()) {
                return new ArrayList<>();
            }
            return objectMapper.readValue(json, new TypeReference<List<Map<String, String>>>() {});
        } catch (JsonProcessingException e) {
            return new ArrayList<>();
        }
    }

    private String serializeHistory(List<Map<String, String>> history) {
        try {
            return objectMapper.writeValueAsString(history);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }
}

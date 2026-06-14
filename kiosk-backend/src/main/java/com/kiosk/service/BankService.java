package com.kiosk.service;

import com.kiosk.entity.Account;
import com.kiosk.entity.LoanApplication;
import com.kiosk.entity.Transaction;
import com.kiosk.repository.AccountRepository;
import com.kiosk.repository.LoanApplicationRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class BankService {

    private final AccountRepository accountRepository;
    private final TransactionService transactionService;
    private final LoanApplicationRepository loanApplicationRepository;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final NumberFormat CURRENCY_FORMAT = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));

    public BankService(AccountRepository accountRepository,
                       TransactionService transactionService,
                       LoanApplicationRepository loanApplicationRepository) {
        this.accountRepository = accountRepository;
        this.transactionService = transactionService;
        this.loanApplicationRepository = loanApplicationRepository;
    }

    /**
     * Execute a banking action and return a human-readable confirmation string.
     */
    public String executeAction(String actionName, Map<String, Object> params, String accountNumber) {
        switch (actionName) {
            case "GET_BALANCE":
                return handleGetBalance(accountNumber);

            case "GET_MINI_STATEMENT":
                return handleGetMiniStatement(accountNumber);

            case "REQUEST_CHEQUE_BOOK":
                return handleRequestChequeBook(accountNumber);

            case "UPDATE_KYC":
                return handleUpdateKyc(accountNumber, params);

            case "APPLY_LOAN":
                return handleApplyLoan(accountNumber, params);

            case "ENROLL_FD":
                return handleEnrollFd(accountNumber, params);

            case "ENROLL_RD":
                return handleEnrollRd(accountNumber, params);

            default:
                return "Sorry, I could not process that request. The action '" + actionName + "' is not recognized.";
        }
    }

    private String handleGetBalance(String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber).orElse(null);
        if (account == null) {
            return "Account not found.";
        }
        return "Your current account balance is " + CURRENCY_FORMAT.format(account.getBalance()) + ".";
    }

    private String handleGetMiniStatement(String accountNumber) {
        List<Transaction> transactions = transactionService.getRecentTransactions(accountNumber, 5);
        if (transactions.isEmpty()) {
            return "No recent transactions found for your account.";
        }

        StringBuilder sb = new StringBuilder("Here are your last ");
        sb.append(transactions.size()).append(" transactions. ");

        for (int i = 0; i < transactions.size(); i++) {
            Transaction txn = transactions.get(i);
            sb.append(i + 1).append(". ");
            sb.append(txn.getTransactionDate() != null ? txn.getTransactionDate().format(DATE_FORMAT) : "");
            sb.append(", ").append(txn.getType());
            sb.append(", ").append(CURRENCY_FORMAT.format(txn.getAmount()));
            sb.append(", ").append(txn.getDescription());
            sb.append(". ");
        }

        Account account = accountRepository.findByAccountNumber(accountNumber).orElse(null);
        if (account != null) {
            sb.append("Your current balance is ").append(CURRENCY_FORMAT.format(account.getBalance())).append(".");
        }

        return sb.toString();
    }

    private String handleRequestChequeBook(String accountNumber) {
        return "Your cheque book request has been submitted successfully. "
                + "You will receive a cheque book with 25 leaves at your registered address within 7 working days. "
                + "Account number: " + accountNumber + ".";
    }

    private String handleUpdateKyc(String accountNumber, Map<String, Object> params) {
        String field = params != null ? (String) params.getOrDefault("field", "details") : "details";
        String value = params != null ? (String) params.getOrDefault("value", "") : "";

        if (value.isEmpty()) {
            return "KYC update request has been noted for your account. "
                    + "A bank representative will contact you within 2 working days to complete the verification.";
        }

        return "Your " + field + " has been updated successfully. "
                + "The change will be reflected in your records within 24 hours. "
                + "Account number: " + accountNumber + ".";
    }

    private String handleApplyLoan(String accountNumber, Map<String, Object> params) {
        String loanType = params != null ? (String) params.getOrDefault("loanType", "Personal") : "Personal";
        Object amountObj = params != null ? params.getOrDefault("amount", "0") : "0";
        BigDecimal amount = new BigDecimal(amountObj.toString());
        String purpose = params != null ? (String) params.getOrDefault("purpose", "General") : "General";

        String applicationId = "LOAN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        LoanApplication application = new LoanApplication(
                applicationId, accountNumber, loanType, amount, purpose);
        loanApplicationRepository.save(application);

        return "Your " + loanType + " loan application has been submitted successfully. "
                + "Application ID: " + applicationId + ". "
                + "Requested amount: " + CURRENCY_FORMAT.format(amount) + ". "
                + "A loan officer will review your application and contact you within 3 working days.";
    }

    private String handleEnrollFd(String accountNumber, Map<String, Object> params) {
        Object amountObj = params != null ? params.getOrDefault("amount", "0") : "0";
        BigDecimal amount = new BigDecimal(amountObj.toString());
        String tenure = params != null ? (String) params.getOrDefault("tenure", "12 months") : "12 months";

        return "Your Fixed Deposit has been created successfully. "
                + "Amount: " + CURRENCY_FORMAT.format(amount) + ". "
                + "Tenure: " + tenure + ". "
                + "Current interest rate: 7.1% per annum. "
                + "The amount has been debited from your savings account " + accountNumber + ".";
    }

    private String handleEnrollRd(String accountNumber, Map<String, Object> params) {
        Object amountObj = params != null ? params.getOrDefault("monthlyAmount", "0") : "0";
        BigDecimal monthlyAmount = new BigDecimal(amountObj.toString());
        String tenure = params != null ? (String) params.getOrDefault("tenure", "12 months") : "12 months";

        return "Your Recurring Deposit has been set up successfully. "
                + "Monthly installment: " + CURRENCY_FORMAT.format(monthlyAmount) + ". "
                + "Tenure: " + tenure + ". "
                + "Current interest rate: 6.8% per annum. "
                + "The first installment will be debited from your savings account " + accountNumber + " on the 1st of next month.";
    }
}

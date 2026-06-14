package com.kiosk.service;

import com.kiosk.entity.Transaction;
import org.springframework.stereotype.Service;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class NotificationService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final NumberFormat CURRENCY_FORMAT = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));

    /**
     * Simulate sending an SMS with the last 5 transactions to the customer's phone.
     */
    public void sendSmsStatement(String phoneNumber, List<Transaction> transactions) {
        StringBuilder sb = new StringBuilder();
        sb.append("[SIMULATED SMS to +91").append(phoneNumber).append("]\n");
        sb.append("SBI Mini Statement - Last ").append(transactions.size()).append(" transactions:\n");

        for (int i = 0; i < transactions.size(); i++) {
            Transaction txn = transactions.get(i);
            sb.append(i + 1).append(". ");
            sb.append(txn.getTransactionDate() != null ? txn.getTransactionDate().format(DATE_FORMAT) : "N/A");
            sb.append(" | ").append(txn.getType());
            sb.append(" | ").append(CURRENCY_FORMAT.format(txn.getAmount()));
            sb.append(" | ").append(txn.getDescription());
            sb.append(" | Bal: ").append(CURRENCY_FORMAT.format(txn.getBalanceAfter()));
            sb.append("\n");
        }

        System.out.println(sb);
    }

    /**
     * Simulate sending an email with the full transaction statement.
     */
    public void sendEmailStatement(String email, List<Transaction> transactions) {
        StringBuilder sb = new StringBuilder();
        sb.append("[SIMULATED EMAIL to ").append(email).append("]\n");
        sb.append("Subject: SBI Account Statement\n");
        sb.append("Dear Customer,\n\n");
        sb.append("Please find your recent transaction statement below:\n\n");
        sb.append(String.format("%-4s %-12s %-10s %-15s %-30s %-15s\n",
                "#", "Date", "Type", "Amount", "Description", "Balance After"));
        sb.append("-".repeat(90)).append("\n");

        for (int i = 0; i < transactions.size(); i++) {
            Transaction txn = transactions.get(i);
            sb.append(String.format("%-4d %-12s %-10s %-15s %-30s %-15s\n",
                    i + 1,
                    txn.getTransactionDate() != null ? txn.getTransactionDate().format(DATE_FORMAT) : "N/A",
                    txn.getType(),
                    CURRENCY_FORMAT.format(txn.getAmount()),
                    txn.getDescription(),
                    CURRENCY_FORMAT.format(txn.getBalanceAfter())));
        }

        sb.append("\nThank you for banking with SBI.\n");

        System.out.println(sb);
    }
}

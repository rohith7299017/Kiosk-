package com.kiosk.service;

import com.kiosk.entity.Transaction;
import com.kiosk.repository.TransactionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    /**
     * Get the most recent transactions for an account, limited by count.
     */
    public List<Transaction> getRecentTransactions(String accountNumber, int limit) {
        return transactionRepository.findByAccountNumberOrderByTransactionDateDesc(
                accountNumber, PageRequest.of(0, limit));
    }
}

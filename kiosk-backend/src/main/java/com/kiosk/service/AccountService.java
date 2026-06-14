package com.kiosk.service;

import com.kiosk.entity.Account;
import com.kiosk.entity.Customer;
import com.kiosk.repository.AccountRepository;
import com.kiosk.repository.CustomerRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;

    private static final int MAX_FAILED_ATTEMPTS = 3;

    public AccountService(AccountRepository accountRepository, CustomerRepository customerRepository) {
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
    }

    /**
     * Verify that an account number exists and return the associated customer.
     * Returns null if the account does not exist.
     */
    public Customer verifyAccount(String accountNumber) {
        Optional<Account> accountOpt = accountRepository.findByAccountNumber(accountNumber);
        if (accountOpt.isEmpty()) {
            return null;
        }

        Account account = accountOpt.get();
        Optional<Customer> customerOpt = customerRepository.findByCustomerId(account.getCustomerId());
        return customerOpt.orElse(null);
    }

    /**
     * Verify the MPIN for an account. Handles lockout logic:
     * - 3 consecutive failures → account locked
     * - Successful verification resets the failure counter
     * Returns: 0 = success, -1 = locked, positive int = remaining attempts
     */
    public int verifyMpin(String accountNumber, String mpin) {
        Optional<Account> accountOpt = accountRepository.findByAccountNumber(accountNumber);
        if (accountOpt.isEmpty()) {
            return -1;
        }

        Account account = accountOpt.get();

        if (account.getIsLocked()) {
            return -1;
        }

        if (account.getMpin().equals(mpin)) {
            account.setFailedAttempts(0);
            accountRepository.save(account);
            return 0;
        }

        int newFailedAttempts = account.getFailedAttempts() + 1;
        account.setFailedAttempts(newFailedAttempts);

        if (newFailedAttempts >= MAX_FAILED_ATTEMPTS) {
            account.setIsLocked(true);
            accountRepository.save(account);
            return -1;
        }

        accountRepository.save(account);
        return MAX_FAILED_ATTEMPTS - newFailedAttempts;
    }

    /**
     * Get the balance for a given account number.
     */
    public BigDecimal getBalance(String accountNumber) {
        Optional<Account> accountOpt = accountRepository.findByAccountNumber(accountNumber);
        return accountOpt.map(Account::getBalance).orElse(null);
    }

    /**
     * Get full account details for a given account number.
     */
    public Account getAccountDetails(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber).orElse(null);
    }
}

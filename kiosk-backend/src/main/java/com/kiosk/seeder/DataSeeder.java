package com.kiosk.seeder;

import com.kiosk.entity.Account;
import com.kiosk.entity.Customer;
import com.kiosk.entity.Transaction;
import com.kiosk.repository.AccountRepository;
import com.kiosk.repository.CustomerRepository;
import com.kiosk.repository.TransactionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Component
public class DataSeeder implements CommandLineRunner {

    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    private static final String DEFAULT_MPIN = "1234";
    private final Random random = new Random(42);

    public DataSeeder(CustomerRepository customerRepository,
                      AccountRepository accountRepository,
                      TransactionRepository transactionRepository) {
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    @Override
    public void run(String... args) {
        if (customerRepository.count() > 0) {
            System.out.println("Database already seeded. Skipping.");
            return;
        }

        System.out.println("Seeding database with mock data...");

        List<Customer> customers = createCustomers();
        customerRepository.saveAll(customers);

        List<Account> accounts = createAccounts(customers);
        accountRepository.saveAll(accounts);

        List<Transaction> transactions = createTransactions(accounts);
        transactionRepository.saveAll(transactions);

        System.out.println("Database seeding complete.");
        System.out.println("  Customers: " + customers.size());
        System.out.println("  Accounts: " + accounts.size());
        System.out.println("  Transactions: " + transactions.size());
        System.out.println("  All MPINs: " + DEFAULT_MPIN);
    }

    private List<Customer> createCustomers() {
        List<Customer> customers = new ArrayList<>();

        customers.add(new Customer("CUST001", "Venkata Ramana Reddy",
                "9876543210", "2345 6789 0123",
                "Flat 201, Sri Lakshmi Residency, Kurnool, Andhra Pradesh", "te"));

        customers.add(new Customer("CUST002", "Lakshmi Devi Pallavi",
                "9876543211", "3456 7890 1234",
                "H.No. 5-2-89, Ramagundam, Peddapalli, Telangana", "te"));

        customers.add(new Customer("CUST003", "Srinivasa Rao Boppana",
                "9876543212", "4567 8901 2345",
                "D.No. 12-4-56, Main Road, Vijayawada, Andhra Pradesh", "te"));

        customers.add(new Customer("CUST004", "Padmavathi Kondapalli",
                "9876543213", "5678 9012 3456",
                "Plot 34, Nellore Town, Nellore, Andhra Pradesh", "te"));

        customers.add(new Customer("CUST005", "Suresh Babu Maddila",
                "9876543214", "6789 0123 4567",
                "H.No. 8-3-21, Warangal Fort Area, Warangal, Telangana", "te"));

        return customers;
    }

    private List<Account> createAccounts(List<Customer> customers) {
        List<Account> accounts = new ArrayList<>();
        BigDecimal[] savingsBalances = {
                new BigDecimal("45230.50"),
                new BigDecimal("12750.75"),
                new BigDecimal("78500.00"),
                new BigDecimal("5890.25"),
                new BigDecimal("67340.80")
        };

        // One savings account per customer
        for (int i = 0; i < customers.size(); i++) {
            String accountNumber = "3002100" + String.format("%04d", i + 1);
            accounts.add(new Account(accountNumber, customers.get(i).getCustomerId(),
                    "SAVINGS", savingsBalances[i], DEFAULT_MPIN));
        }

        // RD accounts for customers 1 and 3 (Venkata Ramana Reddy and Srinivasa Rao)
        accounts.add(new Account("5002100001", customers.get(0).getCustomerId(),
                "RD", new BigDecimal("24000.00"), DEFAULT_MPIN));
        accounts.add(new Account("5002100002", customers.get(2).getCustomerId(),
                "RD", new BigDecimal("36000.00"), DEFAULT_MPIN));

        return accounts;
    }

    private List<Transaction> createTransactions(List<Account> accounts) {
        List<Transaction> transactions = new ArrayList<>();

        // Only create transactions for savings accounts (first 5)
        for (int i = 0; i < 5; i++) {
            Account account = accounts.get(i);
            transactions.addAll(createTransactionsForAccount(account));
        }

        return transactions;
    }

    private List<Transaction> createTransactionsForAccount(Account account) {
        List<Transaction> transactions = new ArrayList<>();
        BigDecimal runningBalance = account.getBalance();
        LocalDateTime baseDate = LocalDateTime.now();

        String[][] transactionTemplates = {
                {"UPI", "CREDIT", "UPI from Ravi Kumar", "1500.00"},
                {"ATM_WITHDRAWAL", "DEBIT", "ATM Withdrawal - SBI ATM Kurnool", "2000.00"},
                {"NEFT_RECEIVED", "CREDIT", "NEFT from Sai Enterprises", "15000.00"},
                {"BILL_PAYMENT", "DEBIT", "Electricity Bill - APSPDCL", "1250.00"},
                {"UPI", "DEBIT", "UPI to Lakshmi General Store", "450.00"},
                {"ATM_WITHDRAWAL", "DEBIT", "ATM Withdrawal - SBI ATM Main Branch", "5000.00"},
                {"NEFT_RECEIVED", "CREDIT", "Salary Credit - June 2026", "28000.00"},
                {"UPI", "DEBIT", "UPI to Ganesh Medical Store", "780.00"},
                {"BILL_PAYMENT", "DEBIT", "Mobile Recharge - Jio", "349.00"},
                {"UPI", "CREDIT", "UPI from Suresh - Rent", "3000.00"}
        };

        for (int i = 0; i < 10; i++) {
            String[] template = transactionTemplates[i];
            String type = template[0];
            boolean isCredit = template[1].equals("CREDIT");
            String description = template[2];
            BigDecimal amount = new BigDecimal(template[3]);

            if (isCredit) {
                runningBalance = runningBalance.subtract(amount);
            } else {
                runningBalance = runningBalance.add(amount);
            }

            // Ensure balance doesn't go negative in history
            if (runningBalance.compareTo(BigDecimal.ZERO) < 0) {
                runningBalance = new BigDecimal("1000.00");
            }

            BigDecimal balanceAfter;
            if (isCredit) {
                balanceAfter = runningBalance.add(amount);
                runningBalance = balanceAfter;
            } else {
                balanceAfter = runningBalance.subtract(amount);
                runningBalance = balanceAfter;
            }

            // Ensure balanceAfter doesn't go negative
            if (balanceAfter.compareTo(BigDecimal.ZERO) < 0) {
                balanceAfter = amount;
            }

            LocalDateTime txnDate = baseDate.minusDays((long) (i + 1) * 3).minusHours(random.nextInt(12));

            transactions.add(new Transaction(
                    account.getAccountNumber(), type, amount,
                    description, balanceAfter.setScale(2, RoundingMode.HALF_UP), txnDate));
        }

        return transactions;
    }
}

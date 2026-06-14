package com.kiosk.repository;

import com.kiosk.entity.Transaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByAccountNumberOrderByTransactionDateDesc(String accountNumber, Pageable pageable);

    List<Transaction> findByAccountNumberOrderByTransactionDateDesc(String accountNumber);
}

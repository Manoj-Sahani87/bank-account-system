package com.example.bankaccountsystem.repository;

import com.example.bankaccountsystem.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByAccountIdOrderByCreatedAtDescIdDesc(Long accountId);
}

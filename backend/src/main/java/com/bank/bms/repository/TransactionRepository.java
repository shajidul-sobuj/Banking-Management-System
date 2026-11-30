package com.bank.bms.repository;

import com.bank.bms.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByAccountIdOrderByTimestampDesc(Long accountId);

    List<Transaction> findAllByOrderByTimestampDesc();

    List<Transaction> findByAccountEmailIgnoreCaseOrderByTimestampDesc(String email);

    long countByAccountEmailIgnoreCase(String email);
}

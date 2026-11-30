package com.bank.bms.repository;

import com.bank.bms.model.AccountStatus;
import com.bank.bms.model.BankAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BankAccountRepository extends JpaRepository<BankAccount, Long> {

    Optional<BankAccount> findByAccountNumber(String accountNumber);

    boolean existsByAccountNumber(String accountNumber);

    List<BankAccount> findAllByOrderByCreatedAtDesc();

    List<BankAccount> findByEmailIgnoreCaseOrderByCreatedAtDesc(String email);

    List<BankAccount> findByStatusOrderByHolderNameAsc(AccountStatus status);
}

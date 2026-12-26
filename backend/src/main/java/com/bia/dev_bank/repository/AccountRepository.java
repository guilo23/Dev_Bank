package com.bia.dev_bank.repository;

import com.bia.dev_bank.entity.Account;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountRepository extends JpaRepository<Account, String> {
  Optional<Account> findByAccountNumber(String accountNumber);

  /** SELECT ... FOR UPDATE. Must be the first read of the account in the transaction. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT a FROM Account a WHERE a.accountNumber = :accountNumber")
  Optional<Account> findForUpdate(@Param("accountNumber") String accountNumber);

  List<Account> findByCustomerIdOrderByAccountNumber(Long customerId);

  boolean existsByCustomerId(Long customerId);

  boolean existsByAccountNumberAndCustomerId(String accountNumber, Long customerId);
}

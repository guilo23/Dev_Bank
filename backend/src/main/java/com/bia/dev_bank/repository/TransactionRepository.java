package com.bia.dev_bank.repository;

import com.bia.dev_bank.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
  /** Money in and out of the account, newest first. */
  @EntityGraph(attributePaths = {"originAccount.customer", "destinyAccount.customer"})
  @Query(
      """
          SELECT t FROM Transaction t
          WHERE t.originAccount.accountNumber = :accountNumber
             OR t.destinyAccount.accountNumber = :accountNumber
          ORDER BY t.transactionDate DESC, t.id DESC
          """)
  Page<Transaction> findStatement(@Param("accountNumber") String accountNumber, Pageable pageable);

  @Query(
      """
          SELECT COUNT(t) > 0 FROM Transaction t
          WHERE t.originAccount.accountNumber = :accountNumber
             OR t.destinyAccount.accountNumber = :accountNumber
          """)
  boolean existsForAccount(@Param("accountNumber") String accountNumber);

  @Query(
      """
          SELECT COUNT(t) > 0 FROM Transaction t
          LEFT JOIN t.originAccount origin
          LEFT JOIN t.destinyAccount destiny
          WHERE t.id = :id
            AND (origin.customer.id = :customerId OR destiny.customer.id = :customerId)
          """)
  boolean isParticipant(@Param("id") Long id, @Param("customerId") Long customerId);
}

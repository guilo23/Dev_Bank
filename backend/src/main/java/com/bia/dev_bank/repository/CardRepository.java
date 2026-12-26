package com.bia.dev_bank.repository;

import com.bia.dev_bank.entity.Card;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CardRepository extends JpaRepository<Card, Long> {
  List<Card> findByAccountAccountNumberOrderById(String accountNumber);

  Optional<Card> findByCardNumber(String cardNumber);

  @Query("SELECT c.account.accountNumber FROM Card c WHERE c.id = :id")
  Optional<String> findAccountNumberById(@Param("id") Long id);

  @Query("SELECT c.account.accountNumber FROM Card c WHERE c.cardNumber = :cardNumber")
  Optional<String> findAccountNumberByCardNumber(@Param("cardNumber") String cardNumber);

  boolean existsByCardNumber(String cardNumber);

  boolean existsByAccountAccountNumber(String accountNumber);

  boolean existsByIdAndAccountCustomerId(Long id, Long customerId);

  boolean existsByCardNumberAndAccountCustomerId(String cardNumber, Long customerId);
}

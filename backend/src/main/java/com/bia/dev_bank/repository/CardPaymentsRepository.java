package com.bia.dev_bank.repository;

import com.bia.dev_bank.entity.CardPayments;
import com.bia.dev_bank.entity.enums.PayedStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CardPaymentsRepository extends JpaRepository<CardPayments, Long> {
  List<CardPayments> findByCardIdOrderByDueDateAscIdAsc(Long cardId);

  List<CardPayments> findByCardIdAndPaidNotAndDueDateBetweenOrderByDueDateAscIdAsc(
      Long cardId, PayedStatus status, LocalDate start, LocalDate end);

  List<CardPayments> findByCardIdOrderByDueDateDescIdDesc(Long cardId);

  @Query("SELECT p.card.account.accountNumber FROM CardPayments p WHERE p.id = :id")
  Optional<String> findAccountNumberById(@Param("id") Long id);

  boolean existsByCardId(Long cardId);

  boolean existsByIdAndCardAccountCustomerId(Long id, Long customerId);
}

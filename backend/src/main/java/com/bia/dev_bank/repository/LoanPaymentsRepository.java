package com.bia.dev_bank.repository;

import com.bia.dev_bank.entity.LoanPayments;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoanPaymentsRepository extends JpaRepository<LoanPayments, Long> {
  List<LoanPayments> findByLoanIdOrderByInstallmentNumber(Long loanId);

  /** Locked because the same installment can be paid from different accounts. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT p FROM LoanPayments p WHERE p.loanPaymentId = :id")
  Optional<LoanPayments> findForUpdate(@Param("id") Long id);

  boolean existsByLoanPaymentIdAndLoanCustomerId(Long loanPaymentId, Long customerId);
}

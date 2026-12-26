package com.bia.dev_bank.dto.loan;

import com.bia.dev_bank.entity.LoanPayments;
import com.bia.dev_bank.entity.enums.PayedStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

public record LoanPaymentsResponse(
    Long id,
    Long loanId,
    int installmentNumber,
    LocalDate scheduledPaymentDate,
    PayedStatus status,
    BigDecimal paymentAmount,
    BigDecimal principalAmount,
    BigDecimal interestAmount,
    BigDecimal paidAmount,
    LocalDate paidDate) {
  public LoanPaymentsResponse(LoanPayments payment) {
    this(
        payment.getLoanPaymentId(),
        payment.getLoan().getId(),
        payment.getInstallmentNumber(),
        payment.getScheduledPaymentDate(),
        payment.getPayedStatus(),
        payment.getPaymentAmount(),
        payment.getPrincipalAmount(),
        payment.getInterestAmount(),
        payment.getPaidAmount(),
        payment.getPaidDate());
  }
}

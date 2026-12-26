package com.bia.dev_bank.dto.payments;

import com.bia.dev_bank.entity.CardPayments;
import com.bia.dev_bank.entity.enums.PayedStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CardPaymentsResponse(
    Long id,
    String cardNumber,
    String productName,
    int installmentNumber,
    int installmentCount,
    BigDecimal installmentAmount,
    BigDecimal paidAmount,
    LocalDate dueDate,
    PayedStatus status) {
  public CardPaymentsResponse(CardPayments payment) {
    this(
        payment.getId(),
        payment.getCard().getCardNumber(),
        payment.getProductName(),
        payment.getInstallmentNumber(),
        payment.getInstallmentCount(),
        payment.getInstallmentAmount(),
        payment.getPaidAmount(),
        payment.getDueDate(),
        payment.getPaid());
  }
}

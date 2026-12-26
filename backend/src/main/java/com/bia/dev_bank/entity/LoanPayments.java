package com.bia.dev_bank.entity;

import com.bia.dev_bank.entity.enums.PayedStatus;
import com.bia.dev_bank.exception.BusinessRuleException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.*;

/** One installment of a loan. */
@Entity
@Table(name = "tb_loan_payments")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class LoanPayments {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long loanPaymentId;

  private int installmentNumber;

  @Column(nullable = false)
  private LocalDate scheduledPaymentDate;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private PayedStatus payedStatus;

  @Column(nullable = false, precision = 15, scale = 2)
  private BigDecimal paymentAmount;

  @Column(nullable = false, precision = 15, scale = 2)
  private BigDecimal principalAmount;

  @Column(nullable = false, precision = 15, scale = 2)
  private BigDecimal interestAmount;

  @Column(nullable = false, precision = 15, scale = 2)
  private BigDecimal paidAmount;

  private LocalDate paidDate;

  @ManyToOne(optional = false)
  @JoinColumn(name = "loan_id")
  private Loan loan;

  public void pay(BigDecimal amount) {
    if (amount.compareTo(paymentAmount.subtract(paidAmount)) > 0) {
      throw new BusinessRuleException("O valor é maior que o restante da parcela");
    }
    paidAmount = paidAmount.add(amount);
    payedStatus = PayedStatus.of(paidAmount, paymentAmount);
    paidDate = LocalDate.now();
  }
}

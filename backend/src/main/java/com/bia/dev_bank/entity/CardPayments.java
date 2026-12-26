package com.bia.dev_bank.entity;

import com.bia.dev_bank.entity.enums.PayedStatus;
import com.bia.dev_bank.exception.BusinessRuleException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.*;

/** One installment of a card purchase. A debit purchase is a single, already paid installment. */
@Entity
@Table(name = "tb_card_payments")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class CardPayments {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String productName;

  @Column(nullable = false, precision = 15, scale = 2)
  private BigDecimal totalBuying;

  /** Position of this installment, from 1 to installmentCount. */
  private int installmentNumber;

  private int installmentCount;

  @Column(nullable = false, precision = 15, scale = 2)
  private BigDecimal installmentAmount;

  @Column(nullable = false, precision = 15, scale = 2)
  private BigDecimal paidAmount;

  @Column(nullable = false)
  private LocalDate dueDate;

  private LocalDate paymentDate;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private PayedStatus paid;

  @ManyToOne(optional = false)
  @JoinColumn(name = "card_id")
  private Card card;

  public BigDecimal outstanding() {
    return installmentAmount.subtract(paidAmount);
  }

  public void pay(BigDecimal amount) {
    if (amount.compareTo(outstanding()) > 0) {
      throw new BusinessRuleException("O valor é maior que o restante da parcela");
    }
    paidAmount = paidAmount.add(amount);
    paid = PayedStatus.of(paidAmount, installmentAmount);
    paymentDate = LocalDate.now();
  }
}

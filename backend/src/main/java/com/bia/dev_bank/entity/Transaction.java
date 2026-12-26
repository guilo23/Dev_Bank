package com.bia.dev_bank.entity;

import com.bia.dev_bank.entity.enums.TransactionType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.*;

/**
 * Ledger entry. Money leaves the origin account and enters the destiny one; deposits and loan
 * disbursements have no origin, while withdrawals and payments have no destiny.
 */
@Entity
@Table(name = "tb_transaction")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class Transaction {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TransactionType type;

  @Column(nullable = false, precision = 15, scale = 2)
  private BigDecimal amount;

  private String description;

  @ManyToOne
  @JoinColumn(name = "origin_account_id")
  private Account originAccount;

  @ManyToOne
  @JoinColumn(name = "destiny_account_id")
  private Account destinyAccount;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "loan_payment_id")
  private LoanPayments loanPayment;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "card_payment_id")
  private CardPayments cardPayment;

  @Column(nullable = false)
  private LocalDate transactionDate;
}

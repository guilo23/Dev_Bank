package com.bia.dev_bank.entity;

import com.bia.dev_bank.entity.enums.AccountType;
import com.bia.dev_bank.exception.BusinessRuleException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tb_account")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Account {
  @Id private String accountNumber;

  @ManyToOne(optional = false)
  @JoinColumn(name = "customer_id")
  private Customer customer;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private AccountType accountType;

  @Column(nullable = false, precision = 15, scale = 2)
  private BigDecimal currentBalance;

  @Column(nullable = false)
  private LocalDate dateOpened;

  /** Only call on an account locked by the current transaction. */
  public void debit(BigDecimal amount) {
    requirePositive(amount);
    if (currentBalance.compareTo(amount) < 0) {
      throw new BusinessRuleException("Saldo insuficiente");
    }
    currentBalance = currentBalance.subtract(amount);
  }

  /** Only call on an account locked by the current transaction. */
  public void credit(BigDecimal amount) {
    requirePositive(amount);
    currentBalance = currentBalance.add(amount);
  }

  private static void requirePositive(BigDecimal amount) {
    if (amount.signum() <= 0) {
      throw new BusinessRuleException("O valor deve ser maior que zero");
    }
  }
}

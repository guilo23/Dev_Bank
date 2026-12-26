package com.bia.dev_bank.entity;

import com.bia.dev_bank.entity.enums.CardType;
import com.bia.dev_bank.exception.BusinessRuleException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tb_card")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Card {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true)
  private String cardNumber;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private CardType cardType;

  /** Null for debit cards, which spend the account balance. */
  @Column(precision = 15, scale = 2)
  private BigDecimal cardLimit;

  /** How much of the limit is in use. */
  @Column(nullable = false, precision = 15, scale = 2)
  private BigDecimal cardBilling;

  @ManyToOne(optional = false)
  @JoinColumn(name = "account_number")
  private Account account;

  public void require(CardType expected) {
    if (cardType != expected) {
      throw new BusinessRuleException(
          expected == CardType.CREDIT
              ? "Operação disponível só para cartão de crédito"
              : "Operação disponível só para cartão de débito");
    }
  }

  public void useLimit(BigDecimal amount) {
    if (cardBilling.add(amount).compareTo(cardLimit) > 0) {
      throw new BusinessRuleException("Limite insuficiente");
    }
    cardBilling = cardBilling.add(amount);
  }

  public void releaseLimit(BigDecimal amount) {
    cardBilling = cardBilling.subtract(amount);
  }

  public void changeLimit(BigDecimal newLimit) {
    require(CardType.CREDIT);
    if (newLimit.compareTo(cardBilling) < 0) {
      throw new BusinessRuleException("O limite não pode ser menor que o valor em uso");
    }
    cardLimit = newLimit;
  }
}

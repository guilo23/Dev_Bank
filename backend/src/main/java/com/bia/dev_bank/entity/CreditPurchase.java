package com.bia.dev_bank.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tb_credit_purchase")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class CreditPurchase {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String productName;

  @Column(nullable = false, precision = 15, scale = 2)
  private BigDecimal amount;

  @Column(nullable = false)
  private LocalDate purchaseDate;

  private Integer installmentNumber;

  @ManyToOne(optional = false)
  @JoinColumn(name = "card_id")
  private Card card;
}

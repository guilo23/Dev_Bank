package com.bia.dev_bank.entity;

import com.bia.dev_bank.entity.enums.LoanType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.*;

@Entity
@Table(name = "tb_loan")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class Loan {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private LoanType loanType;

  @Column(nullable = false)
  private LocalDate startDate;

  @Column(nullable = false, precision = 15, scale = 2)
  private BigDecimal loanAmount;

  private int installments;

  /** Value of the first installment; the others may be one cent lower. */
  @Column(nullable = false, precision = 15, scale = 2)
  private BigDecimal monthlyInstallment;

  @Column(nullable = false, precision = 15, scale = 2)
  private BigDecimal totalPayable;

  /** Flat rate over the whole loan: 0.10 means paying back 10% more than was borrowed. */
  @Column(nullable = false, precision = 7, scale = 4)
  private BigDecimal interestRate;

  @ManyToOne(optional = false)
  @JoinColumn(name = "customer_id")
  private Customer customer;
}

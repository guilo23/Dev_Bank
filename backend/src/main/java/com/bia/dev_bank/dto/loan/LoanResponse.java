package com.bia.dev_bank.dto.loan;

import com.bia.dev_bank.entity.Loan;
import com.bia.dev_bank.entity.enums.LoanType;
import java.math.BigDecimal;
import java.time.LocalDate;

public record LoanResponse(
    Long id,
    LoanType loanType,
    String customerName,
    BigDecimal loanAmount,
    BigDecimal interestRate,
    BigDecimal totalPayable,
    BigDecimal monthlyInstallment,
    int installments,
    LocalDate startDate) {
  public LoanResponse(Loan loan) {
    this(
        loan.getId(),
        loan.getLoanType(),
        loan.getCustomer().getName(),
        loan.getLoanAmount(),
        loan.getInterestRate(),
        loan.getTotalPayable(),
        loan.getMonthlyInstallment(),
        loan.getInstallments(),
        loan.getStartDate());
  }
}

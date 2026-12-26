package com.bia.dev_bank.service;

import com.bia.dev_bank.dto.loan.LoanRequest;
import com.bia.dev_bank.dto.loan.LoanResponse;
import com.bia.dev_bank.entity.Loan;
import com.bia.dev_bank.entity.LoanPayments;
import com.bia.dev_bank.entity.Transaction;
import com.bia.dev_bank.entity.enums.PayedStatus;
import com.bia.dev_bank.entity.enums.TransactionType;
import com.bia.dev_bank.repository.LoanPaymentsRepository;
import com.bia.dev_bank.repository.LoanRepository;
import com.bia.dev_bank.utils.Installments;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LoanService {
  private final LoanRepository loanRepository;
  private final LoanPaymentsRepository loanPaymentsRepository;
  private final LedgerService ledger;

  /** Credits the amount to the account and schedules the installments, starting next month. */
  @Transactional
  public LoanResponse createLoan(LoanRequest request) {
    var account = ledger.lock(request.accountNumber());
    var principal = request.loanAmount();
    var total =
        principal
            .multiply(BigDecimal.ONE.add(request.interestRate()))
            .setScale(2, RoundingMode.HALF_EVEN);
    var amounts = Installments.split(total, request.installments());
    var principals = Installments.split(principal, request.installments());
    var today = LocalDate.now();

    var loan =
        loanRepository.save(
            Loan.builder()
                .loanType(request.loanType())
                .startDate(today)
                .loanAmount(principal)
                .installments(request.installments())
                .monthlyInstallment(amounts.get(0))
                .totalPayable(total)
                .interestRate(request.interestRate())
                .customer(account.getCustomer())
                .build());

    List<LoanPayments> payments = new ArrayList<>();
    for (int i = 0; i < amounts.size(); i++) {
      payments.add(
          LoanPayments.builder()
              .loan(loan)
              .installmentNumber(i + 1)
              .scheduledPaymentDate(today.plusMonths(i + 1L))
              .paymentAmount(amounts.get(i))
              .principalAmount(principals.get(i))
              .interestAmount(amounts.get(i).subtract(principals.get(i)))
              .paidAmount(BigDecimal.ZERO)
              .payedStatus(PayedStatus.TO_PAY)
              .build());
    }
    loanPaymentsRepository.saveAll(payments);

    ledger.post(
        Transaction.builder()
            .type(TransactionType.LOAN_DISBURSEMENT)
            .description("Empréstimo nº " + loan.getId())
            .amount(principal)
            .destinyAccount(account)
            .build());
    return new LoanResponse(loan);
  }

  public List<LoanResponse> findLoansByCustomer(Long customerId) {
    return loanRepository.findByCustomerIdOrderByIdDesc(customerId).stream()
        .map(LoanResponse::new)
        .toList();
  }

  public LoanResponse findLoanById(Long id) {
    return loanRepository
        .findById(id)
        .map(LoanResponse::new)
        .orElseThrow(() -> new EntityNotFoundException("Empréstimo não encontrado"));
  }
}

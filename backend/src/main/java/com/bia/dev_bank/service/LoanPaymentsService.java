package com.bia.dev_bank.service;

import com.bia.dev_bank.dto.loan.LoanPaymentRequest;
import com.bia.dev_bank.dto.loan.LoanPaymentsResponse;
import com.bia.dev_bank.entity.Transaction;
import com.bia.dev_bank.entity.enums.TransactionType;
import com.bia.dev_bank.repository.LoanPaymentsRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LoanPaymentsService {
  private final LoanPaymentsRepository loanPaymentsRepository;
  private final LedgerService ledger;

  public List<LoanPaymentsResponse> getInstallments(Long loanId) {
    return loanPaymentsRepository.findByLoanIdOrderByInstallmentNumber(loanId).stream()
        .map(LoanPaymentsResponse::new)
        .toList();
  }

  public LoanPaymentsResponse getInstallment(Long id) {
    return loanPaymentsRepository
        .findById(id)
        .map(LoanPaymentsResponse::new)
        .orElseThrow(LoanPaymentsService::installmentNotFound);
  }

  /** Pays an installment, fully or in part, from any account of the borrower. */
  @Transactional
  public LoanPaymentsResponse payInstallment(Long id, LoanPaymentRequest request) {
    var account = ledger.lock(request.accountNumber());
    var installment =
        loanPaymentsRepository
            .findForUpdate(id)
            .orElseThrow(LoanPaymentsService::installmentNotFound);
    installment.pay(request.amount());
    ledger.post(
        Transaction.builder()
            .type(TransactionType.LOAN_PAYMENT)
            .description(
                "Empréstimo nº %d (%d/%d)"
                    .formatted(
                        installment.getLoan().getId(),
                        installment.getInstallmentNumber(),
                        installment.getLoan().getInstallments()))
            .amount(request.amount())
            .originAccount(account)
            .loanPayment(installment)
            .build());
    return new LoanPaymentsResponse(installment);
  }

  private static EntityNotFoundException installmentNotFound() {
    return new EntityNotFoundException("Parcela não encontrada");
  }
}

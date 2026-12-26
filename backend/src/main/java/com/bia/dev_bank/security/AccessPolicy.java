package com.bia.dev_bank.security;

import com.bia.dev_bank.repository.AccountRepository;
import com.bia.dev_bank.repository.CardPaymentsRepository;
import com.bia.dev_bank.repository.CardRepository;
import com.bia.dev_bank.repository.LoanPaymentsRepository;
import com.bia.dev_bank.repository.LoanRepository;
import com.bia.dev_bank.repository.TransactionRepository;
import com.bia.dev_bank.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Ownership rules used by {@code @PreAuthorize("@access...")} on the controllers. A resource that
 * does not exist is denied just like someone else's, so ids cannot be probed.
 */
@Component("access")
@RequiredArgsConstructor
public class AccessPolicy {
  private final AccountRepository accounts;
  private final CardRepository cards;
  private final CardPaymentsRepository cardPayments;
  private final LoanRepository loans;
  private final LoanPaymentsRepository loanPayments;
  private final TransactionRepository transactions;
  private final SecurityUtil securityUtil;

  public boolean customer(Long customerId) {
    return securityUtil.getCurrentUserId().equals(customerId);
  }

  public boolean account(String accountNumber) {
    return accounts.existsByAccountNumberAndCustomerId(accountNumber, me());
  }

  public boolean card(Long cardId) {
    return cards.existsByIdAndAccountCustomerId(cardId, me());
  }

  public boolean cardNumber(String cardNumber) {
    return cards.existsByCardNumberAndAccountCustomerId(cardNumber, me());
  }

  public boolean cardPayment(Long cardPaymentId) {
    return cardPayments.existsByIdAndCardAccountCustomerId(cardPaymentId, me());
  }

  public boolean loan(Long loanId) {
    return loans.existsByIdAndCustomerId(loanId, me());
  }

  public boolean loanPayment(Long loanPaymentId) {
    return loanPayments.existsByLoanPaymentIdAndLoanCustomerId(loanPaymentId, me());
  }

  public boolean transaction(Long transactionId) {
    return transactions.isParticipant(transactionId, me());
  }

  private Long me() {
    return securityUtil.getCurrentUserId();
  }
}

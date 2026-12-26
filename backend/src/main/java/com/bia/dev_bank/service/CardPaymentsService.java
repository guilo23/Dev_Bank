package com.bia.dev_bank.service;

import com.bia.dev_bank.dto.payments.CardPaymentsResponse;
import com.bia.dev_bank.entity.Account;
import com.bia.dev_bank.entity.CardPayments;
import com.bia.dev_bank.entity.Transaction;
import com.bia.dev_bank.entity.enums.PayedStatus;
import com.bia.dev_bank.entity.enums.TransactionType;
import com.bia.dev_bank.repository.CardPaymentsRepository;
import com.bia.dev_bank.repository.CardRepository;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CardPaymentsService {
  private final CardPaymentsRepository cardPaymentsRepository;
  private final CardRepository cardRepository;
  private final LedgerService ledger;

  public CardPaymentsResponse getInstallment(Long id) {
    return cardPaymentsRepository
        .findById(id)
        .map(CardPaymentsResponse::new)
        .orElseThrow(CardPaymentsService::notFound);
  }

  public List<CardPaymentsResponse> getInstallmentsByCard(Long cardId) {
    return cardPaymentsRepository.findByCardIdOrderByDueDateAscIdAsc(cardId).stream()
        .map(CardPaymentsResponse::new)
        .toList();
  }

  public List<CardPaymentsResponse> getBill(Long cardId, YearMonth month) {
    return openInstallments(cardId, month).stream().map(CardPaymentsResponse::new).toList();
  }

  /** Pays an installment, fully or in part. */
  @Transactional
  public CardPaymentsResponse payInstallment(Long id, BigDecimal amount) {
    var account =
        ledger.lock(
            cardPaymentsRepository
                .findAccountNumberById(id)
                .orElseThrow(CardPaymentsService::notFound));
    var installment =
        cardPaymentsRepository.findById(id).orElseThrow(CardPaymentsService::notFound);
    pay(installment, amount, account);
    return new CardPaymentsResponse(installment);
  }

  /** Pays everything still open in the month, or nothing at all if the balance is not enough. */
  @Transactional
  public List<CardPaymentsResponse> payBill(Long cardId, YearMonth month) {
    var account =
        ledger.lock(
            cardRepository
                .findAccountNumberById(cardId)
                .orElseThrow(() -> new EntityNotFoundException("Cartão não encontrado")));
    var installments = openInstallments(cardId, month);
    if (installments.isEmpty()) {
      throw new EntityNotFoundException("Nenhuma parcela em aberto nesse mês");
    }
    installments.forEach(installment -> pay(installment, installment.outstanding(), account));
    return installments.stream().map(CardPaymentsResponse::new).toList();
  }

  private void pay(CardPayments installment, BigDecimal amount, Account account) {
    installment.pay(amount);
    installment.getCard().releaseLimit(amount);
    ledger.post(
        Transaction.builder()
            .type(TransactionType.CARD_PAYMENT)
            .description(
                "%s (%d/%d)"
                    .formatted(
                        installment.getProductName(),
                        installment.getInstallmentNumber(),
                        installment.getInstallmentCount()))
            .amount(amount)
            .originAccount(account)
            .cardPayment(installment)
            .build());
  }

  private List<CardPayments> openInstallments(Long cardId, YearMonth month) {
    return cardPaymentsRepository.findByCardIdAndPaidNotAndDueDateBetweenOrderByDueDateAscIdAsc(
        cardId, PayedStatus.PAYED, month.atDay(1), month.atEndOfMonth());
  }

  private static EntityNotFoundException notFound() {
    return new EntityNotFoundException("Parcela não encontrada");
  }
}

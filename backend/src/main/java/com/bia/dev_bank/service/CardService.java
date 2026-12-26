package com.bia.dev_bank.service;

import com.bia.dev_bank.dto.card.CardResponse;
import com.bia.dev_bank.dto.card.CreditRequest;
import com.bia.dev_bank.dto.payments.CardPaymentsRequest;
import com.bia.dev_bank.dto.payments.CardPaymentsResponse;
import com.bia.dev_bank.entity.Card;
import com.bia.dev_bank.entity.CardPayments;
import com.bia.dev_bank.entity.CreditPurchase;
import com.bia.dev_bank.entity.Transaction;
import com.bia.dev_bank.entity.enums.CardType;
import com.bia.dev_bank.entity.enums.PayedStatus;
import com.bia.dev_bank.entity.enums.TransactionType;
import com.bia.dev_bank.exception.BusinessRuleException;
import com.bia.dev_bank.repository.CardPaymentsRepository;
import com.bia.dev_bank.repository.CardRepository;
import com.bia.dev_bank.repository.CreditPurchaseRepository;
import com.bia.dev_bank.utils.Installments;
import com.bia.dev_bank.utils.NumberGenerator;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CardService {
  private final CardRepository cardRepository;
  private final CardPaymentsRepository cardPaymentsRepository;
  private final CreditPurchaseRepository creditPurchaseRepository;
  private final LedgerService ledger;

  @Transactional
  public CardResponse createCard(CreditRequest request, String accountNumber) {
    boolean isCredit = request.cardType() == CardType.CREDIT;
    if (isCredit && request.cardLimit() == null) {
      throw new BusinessRuleException("Informe o limite do cartão de crédito");
    }
    var account = ledger.lock(accountNumber);
    var card =
        new Card(
            null,
            newCardNumber(),
            request.cardType(),
            isCredit ? request.cardLimit() : null,
            BigDecimal.ZERO,
            account);
    return new CardResponse(cardRepository.save(card));
  }

  @Transactional
  public CardPaymentsResponse buyWithCredit(CardPaymentsRequest request) {
    var card = lockCard(request.cardNumber());
    card.require(CardType.CREDIT);
    card.useLimit(request.totalBuying());

    var today = LocalDate.now();
    var amounts = Installments.split(request.totalBuying(), request.installmentNumber());
    List<CardPayments> installments = new ArrayList<>();
    for (int i = 0; i < amounts.size(); i++) {
      installments.add(
          CardPayments.builder()
              .productName(request.productName())
              .totalBuying(request.totalBuying())
              .installmentNumber(i + 1)
              .installmentCount(amounts.size())
              .installmentAmount(amounts.get(i))
              .paidAmount(BigDecimal.ZERO)
              .dueDate(today.plusMonths(i + 1L))
              .paid(PayedStatus.TO_PAY)
              .card(card)
              .build());
    }
    creditPurchaseRepository.save(
        new CreditPurchase(
            null, request.productName(), request.totalBuying(), today, amounts.size(), card));
    return new CardPaymentsResponse(cardPaymentsRepository.saveAll(installments).get(0));
  }

  @Transactional
  public CardPaymentsResponse buyWithDebit(CardPaymentsRequest request) {
    var card = lockCard(request.cardNumber());
    card.require(CardType.DEBIT);

    var today = LocalDate.now();
    var purchase =
        cardPaymentsRepository.save(
            CardPayments.builder()
                .productName(request.productName())
                .totalBuying(request.totalBuying())
                .installmentNumber(1)
                .installmentCount(1)
                .installmentAmount(request.totalBuying())
                .paidAmount(request.totalBuying())
                .dueDate(today)
                .paymentDate(today)
                .paid(PayedStatus.PAYED)
                .card(card)
                .build());
    ledger.post(
        Transaction.builder()
            .type(TransactionType.DEBIT_PURCHASE)
            .description(request.productName())
            .amount(request.totalBuying())
            .originAccount(card.getAccount())
            .cardPayment(purchase)
            .build());
    return new CardPaymentsResponse(purchase);
  }

  @Transactional
  public CardResponse increaseLimit(Long cardId, BigDecimal extra) {
    var card = lockCard(cardId);
    card.require(CardType.CREDIT);
    card.changeLimit(card.getCardLimit().add(extra));
    return new CardResponse(card);
  }

  @Transactional
  public CardResponse updateLimit(Long cardId, BigDecimal limit) {
    var card = lockCard(cardId);
    card.changeLimit(limit);
    return new CardResponse(card);
  }

  public CardResponse getCard(Long cardId) {
    return cardRepository
        .findById(cardId)
        .map(CardResponse::new)
        .orElseThrow(CardService::notFound);
  }

  public List<CardResponse> getCardsByAccount(String accountNumber) {
    return cardRepository.findByAccountAccountNumberOrderById(accountNumber).stream()
        .map(CardResponse::new)
        .toList();
  }

  @Transactional
  public void deleteCard(Long cardId) {
    var card = lockCard(cardId);
    if (cardPaymentsRepository.existsByCardId(cardId)) {
      throw new BusinessRuleException("Cartões com compras não podem ser excluídos");
    }
    cardRepository.delete(card);
  }

  private Card lockCard(String cardNumber) {
    ledger.lock(
        cardRepository
            .findAccountNumberByCardNumber(cardNumber)
            .orElseThrow(CardService::notFound));
    return cardRepository.findByCardNumber(cardNumber).orElseThrow(CardService::notFound);
  }

  private Card lockCard(Long cardId) {
    ledger.lock(cardRepository.findAccountNumberById(cardId).orElseThrow(CardService::notFound));
    return cardRepository.findById(cardId).orElseThrow(CardService::notFound);
  }

  private String newCardNumber() {
    String number;
    do {
      number = NumberGenerator.cardNumber();
    } while (cardRepository.existsByCardNumber(number));
    return number;
  }

  private static EntityNotFoundException notFound() {
    return new EntityNotFoundException("Cartão não encontrado");
  }
}

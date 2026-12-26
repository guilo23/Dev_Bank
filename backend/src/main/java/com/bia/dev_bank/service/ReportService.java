package com.bia.dev_bank.service;

import com.bia.dev_bank.dto.report.StatementResponse;
import com.bia.dev_bank.dto.transaction.TransactionResponse;
import com.bia.dev_bank.entity.Card;
import com.bia.dev_bank.entity.enums.CardType;
import com.bia.dev_bank.repository.CardPaymentsRepository;
import com.bia.dev_bank.repository.CardRepository;
import com.bia.dev_bank.repository.CreditPurchaseRepository;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {
  private final TransactionService transactionService;
  private final CardRepository cardRepository;
  private final CardPaymentsRepository cardPaymentsRepository;
  private final CreditPurchaseRepository creditPurchaseRepository;

  /** Every movement of the account. Money going out has a negative amount. */
  public List<StatementResponse> accountReport(String accountNumber) {
    return transactionService.getStatement(accountNumber).stream()
        .map(transaction -> toLine(transaction, accountNumber))
        .toList();
  }

  /** Purchases made with one card, by their full price. */
  public List<StatementResponse> cardReport(String cardNumber, CardType type) {
    var card =
        cardRepository
            .findByCardNumber(cardNumber)
            .orElseThrow(() -> new EntityNotFoundException("Cartão não encontrado"));
    card.require(type);
    return purchases(card);
  }

  /** Account movements plus credit purchases, which only reach the account when paid. */
  public List<StatementResponse> fullReport(String accountNumber) {
    List<StatementResponse> lines = new ArrayList<>(accountReport(accountNumber));
    cardRepository.findByAccountAccountNumberOrderById(accountNumber).stream()
        .filter(card -> card.getCardType() == CardType.CREDIT)
        .forEach(card -> lines.addAll(purchases(card)));
    lines.sort(Comparator.comparing(StatementResponse::timeStamp).reversed());
    return lines;
  }

  private List<StatementResponse> purchases(Card card) {
    if (card.getCardType() == CardType.CREDIT) {
      return creditPurchaseRepository.findByCardIdOrderByIdDesc(card.getId()).stream()
          .map(p -> purchase("CREDIT", p.getAmount(), p.getPurchaseDate(), p.getProductName()))
          .toList();
    }
    return cardPaymentsRepository.findByCardIdOrderByDueDateDescIdDesc(card.getId()).stream()
        .map(p -> purchase("DEBIT", p.getTotalBuying(), p.getPaymentDate(), p.getProductName()))
        .toList();
  }

  private static StatementResponse purchase(
      String kind, BigDecimal amount, LocalDate date, String product) {
    return new StatementResponse(kind + "_PURCHASE", amount.negate(), date, product);
  }

  private static StatementResponse toLine(TransactionResponse transaction, String accountNumber) {
    boolean isIncoming = accountNumber.equals(transaction.destinyAccountNumber());
    BigDecimal amount = transaction.amount();
    return new StatementResponse(
        transaction.type().name(),
        isIncoming ? amount : amount.negate(),
        transaction.transactionDate(),
        transaction.description());
  }
}

package com.bia.dev_bank.serviceTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import com.bia.dev_bank.dto.report.StatementResponse;
import com.bia.dev_bank.dto.transaction.TransactionResponse;
import com.bia.dev_bank.entity.*;
import com.bia.dev_bank.entity.enums.*;
import com.bia.dev_bank.exception.BusinessRuleException;
import com.bia.dev_bank.repository.*;
import com.bia.dev_bank.service.ReportService;
import com.bia.dev_bank.service.TransactionService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ReportServiceTest {
  private static final LocalDate TODAY = LocalDate.now();

  @InjectMocks private ReportService reportService;
  @Mock private TransactionService transactionService;
  @Mock private CardRepository cardRepository;
  @Mock private CardPaymentsRepository cardPaymentsRepository;
  @Mock private CreditPurchaseRepository creditPurchaseRepository;

  private Card debitCard;
  private Card creditCard;

  @BeforeEach
  void setup() {
    debitCard = new Card(1L, "DEBIT123", CardType.DEBIT, null, BigDecimal.ZERO, null);
    creditCard = new Card(2L, "CREDIT123", CardType.CREDIT, BigDecimal.TEN, BigDecimal.ZERO, null);
  }

  private static TransactionResponse transaction(
      TransactionType type, String amount, String description, String origin, String destiny) {
    return new TransactionResponse(
        1L, type, new BigDecimal(amount), description, origin, null, destiny, null, TODAY);
  }

  @Test
  void shouldReturnAllStatementsForAccount() {
    when(transactionService.getStatement("000001"))
        .thenReturn(
            List.of(
                transaction(TransactionType.TRANSFER, "500.00", "Recebida", "2", "000001"),
                transaction(TransactionType.DEBIT_PURCHASE, "100.00", "Mercado", "000001", null)));
    when(cardRepository.findByAccountAccountNumberOrderById("000001"))
        .thenReturn(List.of(debitCard, creditCard));
    when(creditPurchaseRepository.findByCardIdOrderByIdDesc(2L))
        .thenReturn(
            List.of(
                new CreditPurchase(1L, "Teclado", new BigDecimal("300.00"), TODAY, 2, creditCard)));

    List<StatementResponse> result = reportService.fullReport("000001");

    // The debit purchase is already an account movement, so it must not show up twice.
    assertEquals(3, result.size());
    assertTrue(
        result.contains(
            new StatementResponse("TRANSFER", new BigDecimal("500.00"), TODAY, "Recebida")));
    assertTrue(
        result.contains(
            new StatementResponse("DEBIT_PURCHASE", new BigDecimal("-100.00"), TODAY, "Mercado")));
    assertTrue(
        result.contains(
            new StatementResponse("CREDIT_PURCHASE", new BigDecimal("-300.00"), TODAY, "Teclado")));
  }

  @Test
  void shouldReturnDebitPaymentsReport() {
    when(cardRepository.findByCardNumber("DEBIT123")).thenReturn(Optional.of(debitCard));
    when(cardPaymentsRepository.findByCardIdOrderByDueDateDescIdDesc(1L))
        .thenReturn(List.of(debitPurchase("Produto A"), debitPurchase("Produto B")));

    var result = reportService.cardReport("DEBIT123", CardType.DEBIT);

    assertEquals(2, result.size());
    assertEquals("Produto A", result.get(0).description());
  }

  private static CardPayments debitPurchase(String product) {
    return CardPayments.builder()
        .productName(product)
        .totalBuying(BigDecimal.TEN)
        .paymentDate(TODAY)
        .build();
  }

  @Test
  void shouldReturnCreditPaymentsReport() {
    when(cardRepository.findByCardNumber("CREDIT123")).thenReturn(Optional.of(creditCard));
    when(creditPurchaseRepository.findByCardIdOrderByIdDesc(2L))
        .thenReturn(
            List.of(
                new CreditPurchase(1L, "Teclado", new BigDecimal("150.00"), TODAY, 2, creditCard)));

    var result = reportService.cardReport("CREDIT123", CardType.CREDIT);

    assertEquals(1, result.size());
    assertEquals("Teclado", result.get(0).description());
  }

  @Test
  void shouldRejectReportOfTheWrongCardType() {
    when(cardRepository.findByCardNumber("DEBIT123")).thenReturn(Optional.of(debitCard));

    assertThrows(
        BusinessRuleException.class, () -> reportService.cardReport("DEBIT123", CardType.CREDIT));
  }
}

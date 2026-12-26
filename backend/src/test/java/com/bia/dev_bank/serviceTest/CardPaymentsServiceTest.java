package com.bia.dev_bank.serviceTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.bia.dev_bank.dto.payments.CardPaymentsResponse;
import com.bia.dev_bank.entity.*;
import com.bia.dev_bank.entity.enums.*;
import com.bia.dev_bank.exception.BusinessRuleException;
import com.bia.dev_bank.repository.*;
import com.bia.dev_bank.service.CardPaymentsService;
import com.bia.dev_bank.service.LedgerService;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CardPaymentsServiceTest {
  @Mock private CardPaymentsRepository cardPaymentsRepository;
  @Mock private CardRepository cardRepository;
  @Mock private TransactionRepository transactionRepository;
  @Mock private AccountRepository accountRepository;

  private CardPaymentsService cardPaymentsService;
  private Account account;
  private Card card;
  private CardPayments payment;

  @BeforeEach
  void setup() {
    cardPaymentsService =
        new CardPaymentsService(
            cardPaymentsRepository,
            cardRepository,
            new LedgerService(accountRepository, transactionRepository));
    var customer =
        new Customer(
            1L,
            "João da Silva",
            "joao@email.com",
            "senha123",
            "USER",
            "1985-01-01",
            "111.222.333-44",
            "11999999999");
    account =
        new Account(
            "000123", customer, AccountType.CHECKING, new BigDecimal("1000"), LocalDate.now());
    card =
        new Card(
            1L, "4000", CardType.CREDIT, new BigDecimal("2000"), new BigDecimal("500"), account);
    payment =
        CardPayments.builder()
            .id(1L)
            .card(card)
            .productName("Notebook")
            .installmentNumber(1)
            .installmentCount(1)
            .installmentAmount(new BigDecimal("500"))
            .paidAmount(BigDecimal.ZERO)
            .paid(PayedStatus.TO_PAY)
            .build();
  }

  private void paymentCanBeLocked() {
    when(cardPaymentsRepository.findAccountNumberById(1L)).thenReturn(Optional.of("000123"));
    when(accountRepository.findForUpdate("000123")).thenReturn(Optional.of(account));
    when(cardPaymentsRepository.findById(1L)).thenReturn(Optional.of(payment));
  }

  @Test
  void shouldReturnCardPaymentById() {
    when(cardPaymentsRepository.findById(1L)).thenReturn(Optional.of(payment));

    CardPaymentsResponse response = cardPaymentsService.getInstallment(1L);

    assertEquals("4000", response.cardNumber());
  }

  @Test
  void shouldThrowWhenCardPaymentNotFound() {
    when(cardPaymentsRepository.findById(999L)).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> cardPaymentsService.getInstallment(999L));
  }

  @Test
  void shouldUpdatePaidAmountCorrectly() {
    paymentCanBeLocked();

    cardPaymentsService.payInstallment(1L, new BigDecimal("100"));
    cardPaymentsService.payInstallment(1L, new BigDecimal("200"));

    assertEquals(new BigDecimal("300"), payment.getPaidAmount());
    assertEquals(new BigDecimal("200"), card.getCardBilling());
  }

  @Test
  void shouldSetStatusToPayedWhenPaidEqualsExpected() {
    paymentCanBeLocked();

    cardPaymentsService.payInstallment(1L, new BigDecimal("500"));

    assertEquals(PayedStatus.PAYED, payment.getPaid());
    assertEquals(LocalDate.now(), payment.getPaymentDate());
  }

  @Test
  void shouldSetStatusToPartialWhenPaidLessThanExpected() {
    paymentCanBeLocked();

    cardPaymentsService.payInstallment(1L, new BigDecimal("300"));

    assertEquals(PayedStatus.PARTIAL, payment.getPaid());
    assertEquals(LocalDate.now(), payment.getPaymentDate());
  }

  @Test
  void shouldRejectPayingMoreThanTheInstallment() {
    paymentCanBeLocked();

    assertThrows(
        BusinessRuleException.class,
        () -> cardPaymentsService.payInstallment(1L, new BigDecimal("500.01")));
    verify(transactionRepository, never()).save(any());
  }

  @Test
  void shouldAddTransactionToCardPayments() {
    paymentCanBeLocked();

    cardPaymentsService.payInstallment(1L, new BigDecimal("100"));

    var saved = ArgumentCaptor.forClass(Transaction.class);
    verify(transactionRepository).save(saved.capture());
    assertEquals(new BigDecimal("100"), saved.getValue().getAmount());
    assertEquals(TransactionType.CARD_PAYMENT, saved.getValue().getType());
    assertEquals("João da Silva", saved.getValue().getOriginAccount().getCustomer().getName());
    assertEquals(new BigDecimal("900"), account.getCurrentBalance());
  }
}

package com.bia.dev_bank.serviceTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

import com.bia.dev_bank.dto.card.*;
import com.bia.dev_bank.dto.payments.*;
import com.bia.dev_bank.entity.*;
import com.bia.dev_bank.entity.enums.*;
import com.bia.dev_bank.exception.BusinessRuleException;
import com.bia.dev_bank.repository.*;
import com.bia.dev_bank.service.CardService;
import com.bia.dev_bank.service.LedgerService;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class CardServiceTest {
  private static final String CREDIT_NUMBER = "5555666677778888";
  private static final String DEBIT_NUMBER = "1111222233334444";

  @Mock private CardRepository cardRepository;
  @Mock private CardPaymentsRepository cardPaymentsRepository;
  @Mock private CreditPurchaseRepository creditPurchaseRepository;
  @Mock private AccountRepository accountRepository;
  @Mock private TransactionRepository transactionRepository;

  private CardService cardService;
  private Account account;
  private Card debitCard;
  private Card creditCard;

  @BeforeEach
  void setup() {
    cardService =
        new CardService(
            cardRepository,
            cardPaymentsRepository,
            creditPurchaseRepository,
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
            "123456", customer, AccountType.CHECKING, new BigDecimal("500"), LocalDate.now());
    debitCard = new Card(1L, DEBIT_NUMBER, CardType.DEBIT, null, BigDecimal.ZERO, account);
    creditCard =
        new Card(
            2L,
            CREDIT_NUMBER,
            CardType.CREDIT,
            new BigDecimal("4000"),
            new BigDecimal("1000"),
            account);
    lenient().when(accountRepository.findForUpdate("123456")).thenReturn(Optional.of(account));
    for (var card : List.of(debitCard, creditCard)) {
      var id = card.getId();
      var number = card.getCardNumber();
      lenient().when(cardRepository.findById(id)).thenReturn(Optional.of(card));
      lenient().when(cardRepository.findByCardNumber(number)).thenReturn(Optional.of(card));
      lenient().when(cardRepository.findAccountNumberById(id)).thenReturn(Optional.of("123456"));
      lenient()
          .when(cardRepository.findAccountNumberByCardNumber(number))
          .thenReturn(Optional.of("123456"));
    }
  }

  @Test
  void shouldCreateDebitCardSuccessfully() {
    when(cardRepository.save(any(Card.class))).thenAnswer(i -> i.getArgument(0));

    CardResponse response =
        cardService.createCard(new CreditRequest(CardType.DEBIT, null), "123456");

    assertEquals(16, response.cardNumber().length());
    assertNull(response.cardLimit());
    verify(cardRepository).save(any(Card.class));
  }

  @Test
  void shouldCreateCreditCardSuccessfully() {
    when(cardRepository.save(any(Card.class))).thenAnswer(i -> i.getArgument(0));

    CardResponse response =
        cardService.createCard(
            new CreditRequest(CardType.CREDIT, new BigDecimal("2000")), "123456");

    assertEquals(16, response.cardNumber().length());
    assertEquals(new BigDecimal("2000"), response.cardLimit());
    verify(cardRepository).save(any(Card.class));
  }

  @Test
  void shouldAddCreditCardPaymentSuccessfully() {
    when(cardPaymentsRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));

    CardPaymentsResponse response =
        cardService.buyWithCredit(
            new CardPaymentsRequest(CREDIT_NUMBER, "Notebook", new BigDecimal("3000.00"), 3));

    assertEquals(CREDIT_NUMBER, response.cardNumber());
    assertEquals("Notebook", response.productName());
    assertEquals(1, response.installmentNumber());
    assertEquals(3, response.installmentCount());
    assertEquals(new BigDecimal("1000.00"), response.installmentAmount());
    assertEquals(new BigDecimal("4000.00"), creditCard.getCardBilling());
    verify(cardPaymentsRepository, times(1)).saveAll(anyList());
    verify(creditPurchaseRepository).save(any(CreditPurchase.class));
  }

  @Test
  void shouldThrowExceptionWhenAccountNotFoundOnCreate() {
    when(accountRepository.findForUpdate("000000")).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class,
        () -> cardService.createCard(new CreditRequest(CardType.DEBIT, null), "000000"));
  }

  @Test
  void shouldReturnCardById() {
    assertEquals(DEBIT_NUMBER, cardService.getCard(1L).cardNumber());
  }

  @Test
  void shouldThrowExceptionWhenCardNotFoundById() {
    when(cardRepository.findById(99L)).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> cardService.getCard(99L));
  }

  @Test
  void shouldReturnCardsByAccountNumber() {
    when(cardRepository.findByAccountAccountNumberOrderById("123456"))
        .thenReturn(List.of(debitCard));

    List<CardResponse> responses = cardService.getCardsByAccount("123456");

    assertEquals(1, responses.size());
    assertEquals(DEBIT_NUMBER, responses.get(0).cardNumber());
  }

  @Test
  void shouldUpdateCardLimitSuccessfully() {
    assertEquals(
        new BigDecimal("5000"), cardService.updateLimit(2L, new BigDecimal("5000")).cardLimit());
  }

  @Test
  void shouldRejectLimitBelowWhatIsInUse() {
    assertThrows(
        BusinessRuleException.class, () -> cardService.updateLimit(2L, new BigDecimal("999")));
  }

  @Test
  void shouldDeleteCardById() {
    cardService.deleteCard(1L);

    verify(cardRepository).delete(debitCard);
  }

  @Test
  void shouldThrowExceptionWhenDeletingNonExistentCard() {
    when(cardRepository.findAccountNumberById(99L)).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> cardService.deleteCard(99L));
  }

  @Test
  void shouldIncreaseLimitSuccessfully() {
    cardService.increaseLimit(2L, new BigDecimal("500"));

    assertEquals(new BigDecimal("4500"), creditCard.getCardLimit());
  }

  @Test
  void shouldAddDebitCardPaymentSuccessfully() {
    when(cardPaymentsRepository.save(any(CardPayments.class))).thenAnswer(i -> i.getArgument(0));

    CardPaymentsResponse response =
        cardService.buyWithDebit(
            new CardPaymentsRequest(DEBIT_NUMBER, "Fone", new BigDecimal("300"), 1));

    assertEquals("Fone", response.productName());
    assertEquals(new BigDecimal("300"), response.installmentAmount());
    assertEquals(new BigDecimal("200"), account.getCurrentBalance());
  }
}

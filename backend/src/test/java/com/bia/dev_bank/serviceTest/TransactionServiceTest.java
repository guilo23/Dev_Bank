package com.bia.dev_bank.serviceTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.bia.dev_bank.dto.transaction.TransactionRequest;
import com.bia.dev_bank.dto.transaction.TransactionResponse;
import com.bia.dev_bank.entity.*;
import com.bia.dev_bank.entity.enums.TransactionType;
import com.bia.dev_bank.exception.BusinessRuleException;
import com.bia.dev_bank.repository.*;
import com.bia.dev_bank.service.LedgerService;
import com.bia.dev_bank.service.TransactionService;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
public class TransactionServiceTest {
  @Mock private TransactionRepository transactionRepository;
  @Mock private AccountRepository accountRepository;

  private TransactionService transactionService;
  private Account originAccount;
  private Account destinyAccount;

  @BeforeEach
  void setup() {
    transactionService =
        new TransactionService(
            transactionRepository, new LedgerService(accountRepository, transactionRepository));
    originAccount = account("123", "Carlos");
    destinyAccount = account("456", "Maria");
  }

  private static Account account(String number, String owner) {
    var customer = new Customer();
    customer.setName(owner);
    var account = new Account();
    account.setAccountNumber(number);
    account.setCustomer(customer);
    account.setCurrentBalance(new BigDecimal("500"));
    return account;
  }

  private static Transaction transaction(String amount, Account origin, Account destiny) {
    return Transaction.builder()
        .id(1L)
        .type(TransactionType.TRANSFER)
        .amount(new BigDecimal(amount))
        .originAccount(origin)
        .destinyAccount(destiny)
        .transactionDate(LocalDate.of(2025, 6, 10))
        .build();
  }

  private void statementOf123Has(Transaction... transactions) {
    when(transactionRepository.findStatement(eq("123"), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(transactions)));
  }

  @Test
  void shouldCreateTransactionSuccessfully() {
    when(accountRepository.findForUpdate("123")).thenReturn(Optional.of(originAccount));
    when(accountRepository.findForUpdate("456")).thenReturn(Optional.of(destinyAccount));
    when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArgument(0));

    TransactionResponse response =
        transactionService.transfer(new TransactionRequest(new BigDecimal("100"), "456"), "123");

    assertEquals(new BigDecimal("100"), response.amount());
    assertEquals("Carlos", response.senderName());
    assertEquals("Maria", response.receiverName());
    assertNotNull(response.transactionDate());
    assertEquals(new BigDecimal("400"), originAccount.getCurrentBalance());
    assertEquals(new BigDecimal("600"), destinyAccount.getCurrentBalance());
    verify(transactionRepository).save(any(Transaction.class));
  }

  @Test
  void shouldRejectTransferToTheSameAccount() {
    assertThrows(
        BusinessRuleException.class,
        () -> transactionService.transfer(new TransactionRequest(BigDecimal.TEN, "123"), "123"));
  }

  @Test
  void shouldThrowExceptionWhenOriginAccountNotFound() {
    when(accountRepository.findForUpdate("123")).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class,
        () -> transactionService.transfer(new TransactionRequest(BigDecimal.TEN, "456"), "123"));
  }

  @Test
  void shouldReturnTransactionById() {
    when(transactionRepository.findById(1L))
        .thenReturn(Optional.of(transaction("75", originAccount, destinyAccount)));

    TransactionResponse response = transactionService.getTransaction(1L);

    assertEquals(new BigDecimal("75"), response.amount());
    assertEquals("Maria", response.receiverName());
  }

  @Test
  void shouldReturnTransactionsByAccountNumber() {
    statementOf123Has(transaction("30", originAccount, destinyAccount));

    List<TransactionResponse> responses = transactionService.getStatement("123");

    assertEquals(1, responses.size());
    assertEquals(new BigDecimal("30"), responses.get(0).amount());
  }

  @Test
  void shouldReturnStatementForValidDestinyAccount() {
    statementOf123Has(transaction("200", originAccount, destinyAccount));

    var response = transactionService.getStatement("123").get(0);

    assertEquals(TransactionType.TRANSFER, response.type());
    assertEquals(LocalDate.of(2025, 6, 10), response.transactionDate());
    assertEquals("456", response.destinyAccountNumber());
    assertEquals("Maria", response.receiverName());
  }

  @Test
  void shouldHandleNullDestinyAccountOrCustomer() {
    statementOf123Has(transaction("150", originAccount, null));

    var response = transactionService.getStatement("123").get(0);

    assertEquals(new BigDecimal("150"), response.amount());
    assertNull(response.destinyAccountNumber());
    assertNull(response.receiverName());
  }

  @Test
  void shouldGetAllTransactionsForAccount() {
    statementOf123Has(
        transaction("100", originAccount, destinyAccount),
        transaction("200", destinyAccount, originAccount));

    assertEquals(2, transactionService.getStatement("123").size());
  }
}

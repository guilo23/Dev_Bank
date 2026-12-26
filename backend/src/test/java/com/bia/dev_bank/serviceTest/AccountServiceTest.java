package com.bia.dev_bank.serviceTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bia.dev_bank.dto.account.AccountRequest;
import com.bia.dev_bank.dto.account.AccountResponse;
import com.bia.dev_bank.entity.Account;
import com.bia.dev_bank.entity.Customer;
import com.bia.dev_bank.entity.Transaction;
import com.bia.dev_bank.entity.enums.AccountType;
import com.bia.dev_bank.exception.BusinessRuleException;
import com.bia.dev_bank.repository.AccountRepository;
import com.bia.dev_bank.repository.CardRepository;
import com.bia.dev_bank.repository.CustomerRepository;
import com.bia.dev_bank.repository.TransactionRepository;
import com.bia.dev_bank.service.AccountService;
import com.bia.dev_bank.service.LedgerService;
import com.bia.dev_bank.utils.NumberGenerator;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
public class AccountServiceTest {
  @Mock private AccountRepository accountRepository;
  @Mock private CustomerRepository customerRepository;

  @Mock private CardRepository cardRepository;
  @Mock private TransactionRepository transactionRepository;

  private AccountService accountService;

  private Customer customer;
  private Account account;
  private AccountType accountType;

  @BeforeEach
  void setup() {
    accountService =
        new AccountService(
            accountRepository,
            cardRepository,
            customerRepository,
            transactionRepository,
            new LedgerService(accountRepository, transactionRepository));
    customer =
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
            "12345678-9",
            customer,
            AccountType.CHECKING,
            BigDecimal.valueOf(500.0),
            LocalDate.now());
  }

  @Test
  void shouldMakeDebitSucelly() {
    when(accountRepository.findForUpdate("12345678-9")).thenReturn(Optional.of(account));
    accountService.withdraw("12345678-9", BigDecimal.valueOf(200.0));
    assertEquals(BigDecimal.valueOf(300.0), account.getCurrentBalance());
    verify(transactionRepository).save(any(Transaction.class));
  }

  @Test
  void shouldThrowExceptionOnInsufficientBalance() {
    account.setCurrentBalance(BigDecimal.valueOf(100));
    when(accountRepository.findForUpdate("12345678-9")).thenReturn(Optional.of(account));
    assertThrows(
        BusinessRuleException.class,
        () -> accountService.withdraw("12345678-9", BigDecimal.valueOf(200.0)));
  }

  @Test
  void shouldMakeCreditSucelly() {
    when(accountRepository.findForUpdate("12345678-9")).thenReturn(Optional.of(account));
    accountService.deposit("12345678-9", BigDecimal.valueOf(200.0));
    assertEquals(BigDecimal.valueOf(700.0), account.getCurrentBalance());
    verify(transactionRepository).save(any(Transaction.class));
  }

  @Test
  void ShouldCreateAccountSucelly() {
    var request = new AccountRequest(AccountType.CHECKING, BigDecimal.valueOf(150.0));
    when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
    when(accountRepository.save(any(Account.class))).thenAnswer(i -> i.getArgument(0));

    var response = accountService.createAccount(request, 1L);
    assertEquals("João da Silva", response.customerName());
    assertEquals(AccountType.CHECKING, response.accountType());
    assertEquals(BigDecimal.valueOf(150.0), response.currentBalance());
  }

  @Test
  void ShouldFindAccountById() {
    when(accountRepository.findByAccountNumber("12345678-9")).thenReturn(Optional.of(account));
    var response = accountService.getAccount("12345678-9");
    assertEquals("João da Silva", response.customerName());
    assertEquals(BigDecimal.valueOf(500.0), response.currentBalance());
  }

  @Test
  void shouldDepositToAccountSuccessfully() {
    String accountNumber = "000123";
    BigDecimal depositAmount = new BigDecimal("500.00");

    Customer customer = new Customer();
    customer.setName("Maria");

    Account account = new Account();
    account.setAccountNumber(accountNumber);
    account.setCustomer(customer);
    account.setAccountType(AccountType.CHECKING);
    account.setCurrentBalance(new BigDecimal("1000.00"));

    when(accountRepository.findForUpdate(accountNumber)).thenReturn(Optional.of(account));

    AccountResponse response = accountService.deposit(accountNumber, depositAmount);

    assertEquals(accountNumber, response.accountNumber());
    assertEquals("Maria", response.customerName());
    assertEquals(AccountType.CHECKING, response.accountType());
    assertEquals(new BigDecimal("1500.00"), response.currentBalance());
    verify(transactionRepository).save(any(Transaction.class));
  }

  @Test
  void shouldWithdrawFromAccountSuccessfully() {
    String accountNumber = "000123";
    BigDecimal withdrawAmount = new BigDecimal("300.00");

    Customer customer = new Customer();
    customer.setName("Carlos");

    Account account = new Account();
    account.setAccountNumber(accountNumber);
    account.setCustomer(customer);
    account.setAccountType(AccountType.SAVINGS);
    account.setCurrentBalance(new BigDecimal("1000.00"));

    when(accountRepository.findForUpdate(accountNumber)).thenReturn(Optional.of(account));

    AccountResponse response = accountService.withdraw(accountNumber, withdrawAmount);

    assertEquals(accountNumber, response.accountNumber());
    assertEquals("Carlos", response.customerName());
    assertEquals(AccountType.SAVINGS, response.accountType());
    assertEquals(new BigDecimal("700.00"), response.currentBalance());
    verify(transactionRepository).save(any(Transaction.class));
  }

  @Test
  void shouldThrowExceptionWhenAccountNotFoundForDeposit() {
    String accountNumber = "999999";
    BigDecimal amount = new BigDecimal("100.00");

    when(accountRepository.findForUpdate(accountNumber)).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class, () -> accountService.deposit(accountNumber, amount));
  }

  @Test
  void shouldThrowExceptionWhenAccountNotFoundForWithdraw() {
    String accountNumber = "999999";
    BigDecimal amount = new BigDecimal("100.00");

    when(accountRepository.findForUpdate(accountNumber)).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class, () -> accountService.withdraw(accountNumber, amount));
  }

  @Test
  void shouldThrowExceptionWhenAccountNotFound() {
    when(accountRepository.findByAccountNumber("0000000-0")).thenReturn(Optional.empty());
    assertThrows(EntityNotFoundException.class, () -> accountService.getAccount("0000000-0"));
  }

  @Test
  void ShouldDeleteAccountSucelly() {
    when(accountRepository.findForUpdate("12345678-9")).thenReturn(Optional.of(account));
    accountService.deleteAccount("12345678-9");
    verify(accountRepository).delete(account);
  }

  @Test
  void shouldGenerateAccountNumberWithCheckDigit() {
    String accountNumber = NumberGenerator.accountNumber();
    assertEquals(10, accountNumber.length());
  }
}

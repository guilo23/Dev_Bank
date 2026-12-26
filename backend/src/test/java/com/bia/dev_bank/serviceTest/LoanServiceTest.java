package com.bia.dev_bank.serviceTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.bia.dev_bank.dto.loan.LoanRequest;
import com.bia.dev_bank.dto.loan.LoanResponse;
import com.bia.dev_bank.entity.Account;
import com.bia.dev_bank.entity.Customer;
import com.bia.dev_bank.entity.Loan;
import com.bia.dev_bank.entity.enums.LoanType;
import com.bia.dev_bank.repository.AccountRepository;
import com.bia.dev_bank.repository.LoanPaymentsRepository;
import com.bia.dev_bank.repository.LoanRepository;
import com.bia.dev_bank.repository.TransactionRepository;
import com.bia.dev_bank.service.LedgerService;
import com.bia.dev_bank.service.LoanService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
class LoanServiceTest {

  private LoanRepository loanRepository;
  private AccountRepository accountRepository;
  private LoanPaymentsRepository loanPaymentsRepository;
  private LoanService loanService;

  @BeforeEach
  void setUp() {
    loanRepository = mock(LoanRepository.class);
    accountRepository = mock(AccountRepository.class);
    loanPaymentsRepository = mock(LoanPaymentsRepository.class);
    loanService =
        new LoanService(
            loanRepository,
            loanPaymentsRepository,
            new LedgerService(accountRepository, mock(TransactionRepository.class)));
  }

  @Test
  void shouldCreateLoanSuccessfully() {
    // Arrange
    Long customerId = 1L;
    LoanRequest request =
        new LoanRequest(
            "123", new BigDecimal("10000"), new BigDecimal("0.1"), 12, LoanType.PERSONAL);

    Customer customer = new Customer();
    customer.setId(customerId);
    Account account = new Account();
    account.setCustomer(customer);
    account.setCurrentBalance(BigDecimal.ZERO);
    when(accountRepository.findForUpdate("123")).thenReturn(Optional.of(account));
    when(loanRepository.save(any(Loan.class))).thenAnswer(i -> i.getArgument(0));

    ArgumentCaptor<Loan> loanCaptor = ArgumentCaptor.forClass(Loan.class);

    LoanResponse response = loanService.createLoan(request);

    verify(loanRepository, times(1)).save(loanCaptor.capture());
    verify(loanPaymentsRepository, times(1)).saveAll(any());

    Loan savedLoan = loanCaptor.getValue();

    assertEquals(request.loanAmount(), savedLoan.getLoanAmount());
    assertEquals(request.installments(), savedLoan.getInstallments());
    assertEquals(request.interestRate(), savedLoan.getInterestRate());
    assertEquals(request.loanType(), savedLoan.getLoanType());

    assertEquals(response.loanAmount(), request.loanAmount());
    assertEquals(response.installments(), request.installments());
    assertEquals(0, new BigDecimal("11000").compareTo(response.totalPayable()));
    assertEquals(request.loanAmount(), account.getCurrentBalance());
  }

  @Test
  void shouldThrowExceptionWhenAccountNotFound() {
    // Arrange
    LoanRequest request =
        new LoanRequest(
            "123", new BigDecimal("5000"), new BigDecimal("0.15"), 10, LoanType.PERSONAL);
    when(accountRepository.findForUpdate("123")).thenReturn(Optional.empty());

    RuntimeException exception =
        assertThrows(RuntimeException.class, () -> loanService.createLoan(request));

    assertTrue(exception.getMessage().contains("Conta não encontrada"));
  }

  @Test
  void shouldReturnAllLoans() {
    Loan loan1 =
        new Loan(
            1L,
            LoanType.PERSONAL,
            LocalDate.now(),
            new BigDecimal("1000"),
            10,
            null,
            null,
            new BigDecimal("0.1"),
            new Customer());
    Loan loan2 =
        new Loan(
            2L,
            LoanType.BUSINESS,
            LocalDate.now(),
            new BigDecimal("2000"),
            24,
            null,
            null,
            new BigDecimal("0.2"),
            new Customer());

    when(loanRepository.findByCustomerIdOrderByIdDesc(1L)).thenReturn(List.of(loan1, loan2));

    List<LoanResponse> loans = loanService.findLoansByCustomer(1L);

    assertEquals(2, loans.size());
    assertEquals(loan1.getLoanAmount(), loans.get(0).loanAmount());
  }

  @Test
  void shouldReturnLoanById() {

    Long loanId = 1L;
    Loan loan =
        new Loan(
            loanId,
            LoanType.PERSONAL,
            LocalDate.now(),
            new BigDecimal("5000"),
            12,
            null,
            null,
            new BigDecimal("0.1"),
            new Customer());

    when(loanRepository.findById(loanId)).thenReturn(Optional.of(loan));

    LoanResponse response = loanService.findLoanById(loanId);

    assertEquals(loan.getLoanAmount(), response.loanAmount());
    assertEquals(loan.getInstallments(), response.installments());
  }

  @Test
  void shouldThrowExceptionWhenLoanNotFound() {

    Long loanId = 99L;
    when(loanRepository.findById(loanId)).thenReturn(Optional.empty());

    assertThrows(RuntimeException.class, () -> loanService.findLoanById(loanId));
  }
}

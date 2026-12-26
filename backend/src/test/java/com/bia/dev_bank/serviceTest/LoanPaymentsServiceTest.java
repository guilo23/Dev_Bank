package com.bia.dev_bank.serviceTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.bia.dev_bank.dto.loan.LoanPaymentRequest;
import com.bia.dev_bank.dto.loan.LoanPaymentsResponse;
import com.bia.dev_bank.entity.*;
import com.bia.dev_bank.entity.enums.*;
import com.bia.dev_bank.repository.*;
import com.bia.dev_bank.security.AccessPolicy;
import com.bia.dev_bank.service.LedgerService;
import com.bia.dev_bank.service.LoanPaymentsService;
import com.bia.dev_bank.utils.SecurityUtil;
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
class LoanPaymentsServiceTest {
  @Mock private LoanPaymentsRepository loanPaymentsRepository;
  @Mock private TransactionRepository transactionRepository;
  @Mock private AccountRepository accountRepository;
  @Mock private SecurityUtil securityUtil;

  private LoanPaymentsService loanPaymentsService;
  private LoanPayments payment;
  private Account account;

  @BeforeEach
  void setUp() {
    loanPaymentsService =
        new LoanPaymentsService(
            loanPaymentsRepository, new LedgerService(accountRepository, transactionRepository));
    account = new Account();
    account.setAccountNumber("12345");
    account.setCurrentBalance(new BigDecimal("1000.00"));
    payment =
        LoanPayments.builder()
            .loanPaymentId(1L)
            .loan(Loan.builder().id(7L).installments(1).build())
            .installmentNumber(1)
            .paymentAmount(new BigDecimal("150.00"))
            .paidAmount(BigDecimal.ZERO)
            .payedStatus(PayedStatus.TO_PAY)
            .scheduledPaymentDate(LocalDate.now().minusDays(1))
            .build();
  }

  private LoanPaymentsResponse pay(String amount) {
    lenient().when(accountRepository.findForUpdate("12345")).thenReturn(Optional.of(account));
    lenient().when(loanPaymentsRepository.findForUpdate(1L)).thenReturn(Optional.of(payment));
    return loanPaymentsService.payInstallment(
        1L, new LoanPaymentRequest("12345", new BigDecimal(amount)));
  }

  @Test
  void shouldReturnLoanPaymentsById() {
    when(loanPaymentsRepository.findById(1L)).thenReturn(Optional.of(payment));

    assertEquals(1L, loanPaymentsService.getInstallment(1L).id());
  }

  @Test
  void shouldThrowWhenLoanPaymentNotFound() {
    when(loanPaymentsRepository.findById(1L)).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> loanPaymentsService.getInstallment(1L));
  }

  @Test
  void shouldThrowAccessDeniedWhenCustomerIdMismatch() {
    // The rule now lives in the access policy, checked before the service is called.
    var policy =
        new AccessPolicy(null, null, null, null, loanPaymentsRepository, null, securityUtil);
    when(securityUtil.getCurrentUserId()).thenReturn(1L);
    when(loanPaymentsRepository.existsByLoanPaymentIdAndLoanCustomerId(1L, 1L)).thenReturn(false);

    assertFalse(policy.loanPayment(1L));
  }

  @Test
  void shouldUpdatePaidAmountAndStatus() {
    assertEquals(PayedStatus.PARTIAL, pay("50.00").status());
    var result = pay("100.00");

    assertEquals(new BigDecimal("150.00"), result.paidAmount());
    assertEquals(PayedStatus.PAYED, result.status());
    assertEquals(LocalDate.now(), result.paidDate());
  }

  @Test
  void shouldAddTransactionToLoanPayment() {
    pay("100.00");

    var saved = ArgumentCaptor.forClass(Transaction.class);
    verify(transactionRepository).save(saved.capture());
    assertEquals(new BigDecimal("100.00"), saved.getValue().getAmount());
    assertEquals(new BigDecimal("900.00"), account.getCurrentBalance());
  }

  @Test
  void shouldUpdateLoanPaymentStatusToPaid() {
    payment.setPaymentAmount(new BigDecimal("200.00"));

    pay("200.00");

    assertEquals(PayedStatus.PAYED, payment.getPayedStatus());
    assertEquals(LocalDate.now(), payment.getPaidDate());
  }
}

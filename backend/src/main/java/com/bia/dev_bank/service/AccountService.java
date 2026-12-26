package com.bia.dev_bank.service;

import com.bia.dev_bank.dto.account.AccountRequest;
import com.bia.dev_bank.dto.account.AccountResponse;
import com.bia.dev_bank.entity.Account;
import com.bia.dev_bank.entity.Transaction;
import com.bia.dev_bank.entity.enums.TransactionType;
import com.bia.dev_bank.exception.BusinessRuleException;
import com.bia.dev_bank.repository.AccountRepository;
import com.bia.dev_bank.repository.CardRepository;
import com.bia.dev_bank.repository.CustomerRepository;
import com.bia.dev_bank.repository.TransactionRepository;
import com.bia.dev_bank.utils.NumberGenerator;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountService {
  private final AccountRepository accountRepository;
  private final CardRepository cardRepository;
  private final CustomerRepository customerRepository;
  private final TransactionRepository transactionRepository;
  private final LedgerService ledger;

  @Transactional
  public AccountResponse createAccount(AccountRequest request, Long customerId) {
    var customer =
        customerRepository
            .findById(customerId)
            .orElseThrow(() -> new EntityNotFoundException("Cliente não encontrado"));
    var account =
        accountRepository.save(
            new Account(
                newAccountNumber(),
                customer,
                request.accountType(),
                BigDecimal.ZERO,
                LocalDate.now()));
    if (request.currentBalance().signum() > 0) {
      ledger.post(
          Transaction.builder()
              .type(TransactionType.DEPOSIT)
              .description("Depósito inicial")
              .amount(request.currentBalance())
              .destinyAccount(account)
              .build());
    }
    return new AccountResponse(account);
  }

  @Transactional
  public AccountResponse deposit(String accountNumber, BigDecimal amount) {
    var account = ledger.lock(accountNumber);
    ledger.post(
        Transaction.builder()
            .type(TransactionType.DEPOSIT)
            .description("Depósito")
            .amount(amount)
            .destinyAccount(account)
            .build());
    return new AccountResponse(account);
  }

  @Transactional
  public AccountResponse withdraw(String accountNumber, BigDecimal amount) {
    var account = ledger.lock(accountNumber);
    ledger.post(
        Transaction.builder()
            .type(TransactionType.WITHDRAWAL)
            .description("Saque")
            .amount(amount)
            .originAccount(account)
            .build());
    return new AccountResponse(account);
  }

  public AccountResponse getAccount(String accountNumber) {
    return accountRepository
        .findByAccountNumber(accountNumber)
        .map(AccountResponse::new)
        .orElseThrow(() -> new EntityNotFoundException("Conta não encontrada"));
  }

  public List<AccountResponse> getAccountsByCustomer(Long customerId) {
    return accountRepository.findByCustomerIdOrderByAccountNumber(customerId).stream()
        .map(AccountResponse::new)
        .toList();
  }

  /** The ledger is permanent, so only an account that was never used can be deleted. */
  @Transactional
  public void deleteAccount(String accountNumber) {
    var account = ledger.lock(accountNumber);
    if (transactionRepository.existsForAccount(accountNumber)
        || cardRepository.existsByAccountAccountNumber(accountNumber)) {
      throw new BusinessRuleException(
          "Contas com movimentações ou cartões não podem ser excluídas");
    }
    accountRepository.delete(account);
  }

  private String newAccountNumber() {
    String number;
    do {
      number = NumberGenerator.accountNumber();
    } while (accountRepository.existsById(number));
    return number;
  }
}

package com.bia.dev_bank.RepositoryTest;

import static org.junit.jupiter.api.Assertions.*;

import com.bia.dev_bank.entity.Account;
import com.bia.dev_bank.entity.Customer;
import com.bia.dev_bank.entity.Transaction;
import com.bia.dev_bank.entity.enums.AccountType;
import com.bia.dev_bank.entity.enums.TransactionType;
import com.bia.dev_bank.repository.AccountRepository;
import com.bia.dev_bank.repository.CustomerRepository;
import com.bia.dev_bank.repository.TransactionRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
public class TransactionRepositoryTest {
  @Autowired private AccountRepository accountRepository;

  @Autowired private TransactionRepository transactionRepository;
  @Autowired private CustomerRepository customerRepository;

  private Account originAccount;
  private Account destinyAccount;
  private Customer destinyCustomer;
  private Customer originCustomer;

  @BeforeEach
  void setup() {
    originCustomer = customer("Carlos", "1");
    destinyCustomer = customer("Maria", "2");
    originAccount = account("123", originCustomer);
    destinyAccount = account("456", destinyCustomer);
  }

  private Customer customer(String name, String cpf) {
    return customerRepository.save(
        new Customer(
            null, name, name + "@mail.com", "pass", "USER", "1990-01-01", cpf, "11999999999"));
  }

  private Account account(String number, Customer owner) {
    return accountRepository.save(
        new Account(number, owner, AccountType.CHECKING, BigDecimal.TEN, LocalDate.now()));
  }

  @Test
  void shouldfindAndSaveAccount() {
    var transaction =
        Transaction.builder()
            .type(TransactionType.TRANSFER)
            .amount(BigDecimal.valueOf(100.00))
            .originAccount(originAccount)
            .destinyAccount(destinyAccount)
            .transactionDate(LocalDate.now())
            .build();
    var saved = transactionRepository.save(transaction);
    assertNotNull(saved.getId());
    var found = transactionRepository.findById(transaction.getId()).orElse(null);
    assertNotNull(found);
    assertEquals("Maria", found.getDestinyAccount().getCustomer().getName());
    assertEquals(BigDecimal.valueOf(100.00), found.getAmount());
    assertEquals("Carlos", found.getOriginAccount().getCustomer().getName());
  }

  @Test
  void ShouldDeleteAccount() {
    var transaction =
        Transaction.builder()
            .type(TransactionType.TRANSFER)
            .amount(BigDecimal.valueOf(100.00))
            .originAccount(originAccount)
            .destinyAccount(destinyAccount)
            .transactionDate(LocalDate.now())
            .build();
    var saved = transactionRepository.save(transaction);
    transactionRepository.delete(transaction);
    assertTrue(transactionRepository.findById(transaction.getId()).isEmpty());
  }
}

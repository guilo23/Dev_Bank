package com.bia.dev_bank.RepositoryTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.bia.dev_bank.entity.Account;
import com.bia.dev_bank.entity.Card;
import com.bia.dev_bank.entity.Customer;
import com.bia.dev_bank.entity.enums.AccountType;
import com.bia.dev_bank.entity.enums.CardType;
import com.bia.dev_bank.repository.AccountRepository;
import com.bia.dev_bank.repository.CardRepository;
import com.bia.dev_bank.repository.CustomerRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
public class CardRepositoryTest {
  @Autowired private CardRepository cardRepository;
  @Autowired private AccountRepository accountRepository;
  @Autowired private CustomerRepository customerRepository;
  private Account account;

  @BeforeEach
  void setup() {
    var customer =
        customerRepository.save(
            new Customer(
                null, "Ana", "ana@mail.com", "pass", "USER", "1990-01-01", "1", "11999999999"));
    account =
        accountRepository.save(
            new Account("123", customer, AccountType.CHECKING, BigDecimal.TEN, LocalDate.now()));
  }

  @Test
  void shouldCreateandFindCard() {
    var card = new Card(null, "1234", CardType.DEBIT, BigDecimal.ONE, BigDecimal.ONE, account);
    var saved = cardRepository.save(card);
    assertNotNull(saved.getId());
    assertNotNull(saved.getCardType());
  }

  @Test
  void ShouldDeleteCard() {
    var card = new Card(null, "1234", CardType.DEBIT, BigDecimal.ONE, BigDecimal.ONE, account);
    var saved = cardRepository.save(card);
    cardRepository.delete(saved);
    assertTrue(!cardRepository.existsById(saved.getId()));
  }
}

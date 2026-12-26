package com.bia.dev_bank.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

class MoneyTest extends ApiTest {
  private static final String NEXT_MONTH = YearMonth.now().plusMonths(1).toString();

  private Client ana;
  private Client bruno;
  private String anaAccount;
  private String brunoAccount;

  @BeforeEach
  void setUp() {
    ana = newClient("Ana");
    bruno = newClient("Bruno");
    anaAccount = openAccount(ana, "1000.00");
    brunoAccount = openAccount(bruno, "1000.00");
  }

  private Reply transfer(Client from, String origin, String destiny, String amount) {
    return post(
        "/bia/transactions/" + origin,
        from,
        Map.of("amount", new BigDecimal(amount), "destinyAccountNumber", destiny));
  }

  private Reply withdraw(String amount) {
    return post(
        "/bia/account/balanceOut/" + anaAccount, ana, Map.of("amount", new BigDecimal(amount)));
  }

  private JsonNode newCard(String type, String limit) {
    return post(
            "/bia/cards/add/" + anaAccount,
            ana,
            Map.of("cardType", type, "cardLimit", new BigDecimal(limit)))
        .body();
  }

  private Reply buy(String type, JsonNode card, String amount, int installments) {
    return post(
        "/bia/cards/" + type,
        ana,
        Map.of(
            "cardNumber",
            card.get("cardNumber").asText(),
            "productName",
            "Livro",
            "totalBuying",
            new BigDecimal(amount),
            "installmentNumber",
            installments));
  }

  private BigDecimal limitInUse(JsonNode card) {
    return get("/bia/cards/" + card.get("cardId"), ana).body().get("cardBilling").decimalValue();
  }

  /** What came in minus what went out must always be the balance. */
  private void assertLedgerMatchesBalance(Client client, String account) {
    var total = BigDecimal.ZERO;
    for (var line : get("/bia/report/transaction/" + account, client).body()) {
      total = total.add(line.get("amount").decimalValue());
    }
    assertThat(total).isEqualByComparingTo(balance(client, account));
  }

  private static List<Integer> runTogether(List<Callable<Integer>> calls) throws Exception {
    List<Integer> results = new ArrayList<>();
    try (var pool = Executors.newFixedThreadPool(8)) {
      for (var future : pool.invokeAll(calls)) {
        results.add(future.get());
      }
    }
    return results;
  }

  @Test
  void transferMovesMoneyBetweenAccounts() {
    assertThat(transfer(ana, anaAccount, brunoAccount, "250.50").status()).isEqualTo(200);

    assertThat(balance(ana, anaAccount)).isEqualByComparingTo("749.50");
    assertThat(balance(bruno, brunoAccount)).isEqualByComparingTo("1250.50");
    assertLedgerMatchesBalance(ana, anaAccount);
    assertLedgerMatchesBalance(bruno, brunoAccount);
  }

  @Test
  void transferWithoutBalanceLeavesNoTrace() {
    assertThat(transfer(ana, anaAccount, brunoAccount, "1000.01").status()).isEqualTo(422);

    assertThat(balance(ana, anaAccount)).isEqualByComparingTo("1000.00");
    assertThat(get("/bia/transactions/account/" + anaAccount, ana).body()).hasSize(1);
  }

  @Test
  void invalidAmountsAreRejected() {
    for (String amount : List.of("0", "-10", "0.001")) {
      assertThat(withdraw(amount).status()).as(amount).isEqualTo(400);
      assertThat(transfer(ana, anaAccount, brunoAccount, amount).status())
          .as(amount)
          .isEqualTo(400);
    }
    assertThat(transfer(ana, anaAccount, anaAccount, "10").status()).isEqualTo(422);
  }

  @Test
  void simultaneousWithdrawalsNeverOverdraw() throws Exception {
    List<Callable<Integer>> calls = new ArrayList<>();
    for (int i = 0; i < 20; i++) {
      calls.add(() -> withdraw("100.00").status());
    }

    var statuses = runTogether(calls);

    assertThat(statuses).filteredOn(status -> status == 200).hasSize(10);
    assertThat(statuses).filteredOn(status -> status == 422).hasSize(10);
    assertThat(balance(ana, anaAccount)).isEqualByComparingTo("0.00");
    assertLedgerMatchesBalance(ana, anaAccount);
  }

  @Test
  void oppositeTransfersDoNotDeadlock() throws Exception {
    List<Callable<Integer>> calls = new ArrayList<>();
    for (int i = 0; i < 10; i++) {
      calls.add(() -> transfer(ana, anaAccount, brunoAccount, "10").status());
      calls.add(() -> transfer(bruno, brunoAccount, anaAccount, "10").status());
    }

    assertThat(runTogether(calls)).containsOnly(200);
    assertThat(balance(ana, anaAccount)).isEqualByComparingTo("1000.00");
    assertThat(balance(bruno, brunoAccount)).isEqualByComparingTo("1000.00");
  }

  @Test
  void creditPurchaseIsSplitWithoutLosingCents() {
    var card = newCard("CREDIT", "500");

    assertThat(buy("credit", card, "100.00", 3).status()).isEqualTo(200);

    var installments = get("/bia/payments/card-payments?cardId=" + card.get("cardId"), ana).body();
    assertThat(installments)
        .extracting(i -> i.get("installmentNumber").asInt() + ":" + i.get("installmentAmount"))
        .containsExactly("1:33.34", "2:33.33", "3:33.33");
    assertThat(balance(ana, anaAccount)).isEqualByComparingTo("1000.00");
    assertThat(limitInUse(card)).isEqualByComparingTo("100.00");
  }

  @Test
  void purchaseAboveTheLimitIsRefused() {
    var card = newCard("CREDIT", "500");

    assertThat(buy("credit", card, "500.01", 1).status()).isEqualTo(422);
    assertThat(buy("credit", card, "-50", 1).status()).isEqualTo(400);
    assertThat(limitInUse(card)).isEqualByComparingTo("0");
  }

  @Test
  void increasedLimitIsSaved() {
    var card = newCard("CREDIT", "500");
    String path = "/bia/cards/" + card.get("cardId");

    send(HttpMethod.PATCH, path + "/limit", ana.token(), Map.of("amount", 300));

    assertThat(get(path, ana).body().get("cardLimit").decimalValue()).isEqualByComparingTo("800");
  }

  @Test
  void payingTheBillDebitsOnceAndReleasesTheLimit() {
    var card = newCard("CREDIT", "500");
    buy("credit", card, "300.00", 3);
    String billPath = "/bia/cards/credit/" + card.get("cardId");
    var month = Map.of("month", NEXT_MONTH);

    assertThat(post(billPath, ana, month).status()).isEqualTo(200);

    assertThat(balance(ana, anaAccount)).isEqualByComparingTo("900.00");
    assertThat(limitInUse(card)).isEqualByComparingTo("200.00");
    assertThat(post(billPath, ana, month).status()).as("already paid").isEqualTo(404);
    assertLedgerMatchesBalance(ana, anaAccount);
  }

  @Test
  void billIsPaidInFullOrNotAtAll() {
    var card = newCard("CREDIT", "5000");
    buy("credit", card, "600.00", 1);
    buy("credit", card, "600.00", 1);

    var reply = post("/bia/cards/credit/" + card.get("cardId"), ana, Map.of("month", NEXT_MONTH));

    assertThat(reply.status()).isEqualTo(422);
    assertThat(balance(ana, anaAccount)).isEqualByComparingTo("1000.00");
    assertThat(limitInUse(card)).isEqualByComparingTo("1200.00");
  }

  @Test
  void installmentCannotBePaidWithNegativeOrExcessiveAmount() {
    var card = newCard("CREDIT", "500");
    String path =
        "/bia/payments/card/" + buy("credit", card, "100.00", 1).body().get("id").asText();

    assertThat(post(path, ana, Map.of("amount", -50)).status()).isEqualTo(400);
    assertThat(post(path, ana, Map.of("amount", 100.01)).status()).isEqualTo(422);
    assertThat(post(path, ana, Map.of("amount", 40)).body().get("status").asText())
        .isEqualTo("PARTIAL");
    assertThat(post(path, ana, Map.of("amount", 60)).body().get("status").asText())
        .isEqualTo("PAYED");
    assertThat(balance(ana, anaAccount)).isEqualByComparingTo("900.00");
  }

  @Test
  void debitPurchaseLeavesTheAccountImmediately() {
    var card = newCard("DEBIT", "500");

    assertThat(buy("debit", card, "80.00", 1).status()).isEqualTo(200);
    assertThat(buy("debit", card, "920.01", 1).status()).isEqualTo(422);
    assertThat(buy("credit", card, "10.00", 1).status()).as("wrong card type").isEqualTo(422);

    assertThat(balance(ana, anaAccount)).isEqualByComparingTo("920.00");
    assertLedgerMatchesBalance(ana, anaAccount);
  }

  @Test
  void loanIsCreditedAndPaidBackWithItsOwnRate() {
    var request =
        Map.of(
            "accountNumber",
            anaAccount,
            "loanAmount",
            1000,
            "interestRate",
            new BigDecimal("0.10"),
            "installments",
            3,
            "loanType",
            "PERSONAL");

    var loan = post("/bia/loans", ana, request);

    assertThat(loan.status()).isEqualTo(201);
    assertThat(balance(ana, anaAccount)).isEqualByComparingTo("2000.00");
    var installments = get("/bia/loans/" + loan.body().get("id") + "/payments", ana).body();
    assertThat(installments)
        .extracting(i -> i.get("paymentAmount").asText())
        .containsExactly("366.67", "366.67", "366.66");

    String path = "/bia/payments/loan/" + installments.get(0).get("id");
    var payment = Map.of("accountNumber", anaAccount, "amount", new BigDecimal("366.67"));
    assertThat(post(path, ana, payment).body().get("status").asText()).isEqualTo("PAYED");
    assertThat(post(path, ana, payment).status()).as("already paid").isEqualTo(422);
    assertThat(balance(ana, anaAccount)).isEqualByComparingTo("1633.33");
    assertLedgerMatchesBalance(ana, anaAccount);

    assertThat(get("/bia/loans/" + loan.body().get("id"), bruno).status()).isEqualTo(403);
    assertThat(get("/bia/loans", bruno).body()).isEmpty();
  }

  @Test
  void accountWithHistoryCannotBeDeleted() {
    String unused = openAccount(ana, "0.00");

    assertThat(send(HttpMethod.DELETE, "/bia/account/" + anaAccount, ana.token(), null).status())
        .isEqualTo(422);
    assertThat(send(HttpMethod.DELETE, "/bia/account/" + unused, ana.token(), null).status())
        .isEqualTo(204);
  }
}

package com.bia.dev_bank.integration;

import static org.assertj.core.api.Assertions.assertThat;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

class SecurityTest extends ApiTest {
  @Autowired private RequestMappingHandlerMapping requestMappingHandlerMapping;

  private Client ana;
  private Client bruno;
  private String brunoAccount;

  @BeforeEach
  void setUp() {
    ana = newClient("Ana");
    bruno = newClient("Bruno");
    brunoAccount = openAccount(bruno, "1000.00");
  }

  @Test
  void requestsWithoutAValidTokenAreUnauthorized() {
    String path = "/bia/account/" + brunoAccount;

    assertThat(send(HttpMethod.GET, path, null, null).status()).isEqualTo(401);
    assertThat(send(HttpMethod.GET, path, "garbage", null).status()).isEqualTo(401);
  }

  @Test
  void tokenSignedWithTheOldPublicKeyIsRejected() {
    String forged =
        Jwts.builder()
            .setSubject(bruno.email())
            .setExpiration(new Date(System.currentTimeMillis() + 60_000))
            .signWith(Keys.hmacShaKeyFor("01234567890123456789012345678901".getBytes()))
            .compact();

    assertThat(send(HttpMethod.GET, "/bia/account/" + brunoAccount, forged, null).status())
        .isEqualTo(401);
  }

  @Test
  void wrongPasswordIsUnauthorized() {
    var credentials = Map.of("email", ana.email(), "password", "wrong-password");

    assertThat(send(HttpMethod.POST, "/auth/login", null, credentials).status()).isEqualTo(401);
  }

  @Test
  void customerCannotReadSomeoneElsesData() {
    for (String path :
        List.of(
            "/bia/customer/" + bruno.id(),
            "/bia/account/" + brunoAccount,
            "/bia/account/list/" + bruno.id(),
            "/bia/cards/list/" + brunoAccount,
            "/bia/transactions/account/" + brunoAccount,
            "/bia/transactions/page?accountNumber=" + brunoAccount,
            "/bia/report/all/" + brunoAccount)) {
      assertThat(get(path, ana).status()).as(path).isEqualTo(403);
      assertThat(get(path, bruno).status()).as(path).isEqualTo(200);
    }
  }

  @Test
  void customerCannotMoveSomeoneElsesMoney() {
    String anaAccount = openAccount(ana, "0.00");
    var withdrawal = Map.of("amount", 100);
    var transfer = Map.of("amount", 100, "destinyAccountNumber", anaAccount);

    assertThat(post("/bia/account/balanceOut/" + brunoAccount, ana, withdrawal).status())
        .isEqualTo(403);
    assertThat(post("/bia/transactions/" + brunoAccount, ana, transfer).status()).isEqualTo(403);
    assertThat(balance(bruno, brunoAccount)).isEqualByComparingTo("1000.00");
  }

  @Test
  void balanceCannotBeSetDirectly() {
    var reply =
        send(
            HttpMethod.PUT,
            "/bia/account/" + brunoAccount,
            bruno.token(),
            Map.of("currentBalance", 999_999));

    assertThat(reply.status()).isGreaterThanOrEqualTo(400);
    assertThat(balance(bruno, brunoAccount)).isEqualByComparingTo("1000.00");
  }

  @Test
  void transactionPageDoesNotLeakCustomerData() {
    String anaAccount = openAccount(ana, "50.00");
    post(
        "/bia/transactions/" + anaAccount,
        ana,
        Map.of("amount", 10, "destinyAccountNumber", brunoAccount));

    var page = get("/bia/transactions/page?accountNumber=" + anaAccount, ana);

    assertThat(page.status()).isEqualTo(200);
    assertThat(page.body().get("content")).isNotEmpty();
    assertThat(page.text()).doesNotContain("password", "$2a$", bruno.email());
  }

  @Test
  void webAppIsPublic() {
    for (String path : List.of("/index.html", "/js/main.js", "/css/app.css")) {
      assertThat(send(HttpMethod.GET, path, null, null).status()).as(path).isEqualTo(200);
    }
  }

  @Test
  void everyProtectedEndpointDeclaresAnAccessRule() {
    var unprotected =
        requestMappingHandlerMapping.getHandlerMethods().entrySet().stream()
            .filter(e -> e.getKey().getPatternValues().stream().anyMatch(p -> p.startsWith("/bia")))
            .filter(e -> !e.getValue().hasMethodAnnotation(PreAuthorize.class))
            .map(e -> Arrays.toString(e.getKey().getPatternValues().toArray()))
            .toList();

    assertThat(unprotected).isEmpty();
  }
}

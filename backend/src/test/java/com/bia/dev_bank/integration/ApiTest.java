package com.bia.dev_bank.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Drives the API the way a client does: real security, real services and a real database. Nothing
 * is rolled back, so each test registers its own customers.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class ApiTest {
  private static final AtomicInteger SEQUENCE = new AtomicInteger();
  protected static final String PASSWORD = "secret123";

  @Autowired protected MockMvc mvc;
  @Autowired protected ObjectMapper json;

  protected record Client(long id, String name, String email, String token) {}

  protected record Reply(int status, String text, JsonNode body) {}

  protected Reply send(HttpMethod method, String path, String token, Object body) {
    try {
      var call = request(method, path).contentType(MediaType.APPLICATION_JSON);
      if (token != null) {
        call.header("Authorization", "Bearer " + token);
      }
      if (body != null) {
        call.content(json.writeValueAsString(body));
      }
      var response = mvc.perform(call).andReturn().getResponse();
      String text = response.getContentAsString(StandardCharsets.UTF_8);
      boolean isJson = text.startsWith("{") || text.startsWith("[");
      return new Reply(response.getStatus(), text, isJson ? json.readTree(text) : null);
    } catch (Exception e) {
      throw new AssertionError(method + " " + path + " failed", e);
    }
  }

  protected Reply get(String path, Client client) {
    return send(HttpMethod.GET, path, client.token(), null);
  }

  protected Reply post(String path, Client client, Object body) {
    return send(HttpMethod.POST, path, client.token(), body);
  }

  protected Map<String, Object> registration(String name) {
    int n = SEQUENCE.incrementAndGet();
    return Map.of(
        "name",
        name,
        "email",
        "user" + n + "@devbank.test",
        "password",
        PASSWORD,
        "birthday",
        "1990-01-01",
        "CPF",
        String.format("000.000.%03d-%02d", n / 100, n % 100),
        "phoneNumber",
        "11999999999");
  }

  protected Client newClient(String name) {
    var data = registration(name);
    var registered = send(HttpMethod.POST, "/auth/register", null, data);
    String email = (String) data.get("email");
    var login =
        send(HttpMethod.POST, "/auth/login", null, Map.of("email", email, "password", PASSWORD));
    return new Client(
        registered.body().get("id").asLong(), name, email, login.body().get("token").asText());
  }

  protected String openAccount(Client client, String balance) {
    var request = Map.of("accountType", "CHECKING", "currentBalance", new BigDecimal(balance));
    var reply = post("/bia/account/" + client.id(), client, request);
    return reply.body().get("accountNumber").asText();
  }

  protected BigDecimal balance(Client client, String account) {
    return get("/bia/account/" + account, client).body().get("currentBalance").decimalValue();
  }
}

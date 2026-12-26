package com.bia.dev_bank.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

class ErrorHandlingTest extends ApiTest {
  @Test
  void invalidRegistrationListsTheFields() {
    var reply = send(HttpMethod.POST, "/auth/register", null, Map.of("email", "not-an-email"));

    assertThat(reply.status()).isEqualTo(400);
    assertThat(reply.body().get("fields").fieldNames())
        .toIterable()
        .contains("name", "email", "password", "CPF");
  }

  @Test
  void duplicatedEmailIsAConflictAndDoesNotExposeSql() {
    var client = newClient("Ana");
    var duplicated = new HashMap<>(registration("Outra Ana"));
    duplicated.put("email", client.email());

    var reply = send(HttpMethod.POST, "/auth/register", null, duplicated);

    assertThat(reply.status()).isEqualTo(409);
    assertThat(reply.text()).doesNotContainIgnoringCase("insert", "constraint", "sql");
  }

  @Test
  void malformedParametersAreBadRequests() {
    assertThat(get("/bia/customer/abc", newClient("Ana")).status()).isEqualTo(400);
  }
}

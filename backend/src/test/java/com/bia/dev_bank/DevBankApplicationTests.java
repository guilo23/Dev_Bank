package com.bia.dev_bank;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/** Starts with the default (dev) profile, so it also covers the migrations and the demo data. */
@SpringBootTest
class DevBankApplicationTests {
  @Autowired private JdbcTemplate jdbc;

  @Test
  void contextLoads() {
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_customer", Integer.class)).isEqualTo(3);
  }

  @Test
  void demoBalancesMatchTheLedger() {
    var mismatched =
        jdbc.queryForList(
            """
            SELECT a.account_number FROM tb_account a
            WHERE a.current_balance <>
                (SELECT COALESCE(SUM(t.amount), 0) FROM tb_transaction t
                  WHERE t.destiny_account_id = a.account_number)
              - (SELECT COALESCE(SUM(t.amount), 0) FROM tb_transaction t
                  WHERE t.origin_account_id = a.account_number)
            """,
            String.class);

    assertThat(mismatched).isEmpty();
  }
}

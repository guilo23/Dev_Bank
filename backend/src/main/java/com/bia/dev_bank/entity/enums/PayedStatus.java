package com.bia.dev_bank.entity.enums;

import java.math.BigDecimal;

public enum PayedStatus {
  TO_PAY,
  PARTIAL,
  PAYED;

  public static PayedStatus of(BigDecimal paid, BigDecimal expected) {
    if (paid.compareTo(expected) >= 0) {
      return PAYED;
    }
    return paid.signum() > 0 ? PARTIAL : TO_PAY;
  }
}

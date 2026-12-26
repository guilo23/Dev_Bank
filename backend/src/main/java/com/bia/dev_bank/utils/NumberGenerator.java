package com.bia.dev_bank.utils;

import java.security.SecureRandom;
import lombok.experimental.UtilityClass;

@UtilityClass
public class NumberGenerator {
  private static final SecureRandom RANDOM = new SecureRandom();

  /** Eight digits plus a modulo 11 check digit. */
  public static String accountNumber() {
    String number = String.format("%08d", RANDOM.nextInt(100_000_000));
    int sum = 0;
    for (int i = 0; i < number.length(); i++) {
      sum += Character.getNumericValue(number.charAt(i)) * (9 - i);
    }
    int remainder = sum % 11;
    return number + "-" + (remainder < 2 ? 0 : 11 - remainder);
  }

  /** Sixteen digits ending in a Luhn check digit. The 9999 prefix is not used by real issuers. */
  public static String cardNumber() {
    String number =
        "9999"
            + String.format("%05d", RANDOM.nextInt(100_000))
            + String.format("%06d", RANDOM.nextInt(1_000_000));
    int sum = 0;
    for (int i = 0; i < number.length(); i++) {
      int digit = Character.getNumericValue(number.charAt(i));
      if (i % 2 == 0) {
        digit = digit * 2 > 9 ? digit * 2 - 9 : digit * 2;
      }
      sum += digit;
    }
    return number + (10 - sum % 10) % 10;
  }
}

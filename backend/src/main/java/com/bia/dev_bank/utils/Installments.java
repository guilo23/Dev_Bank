package com.bia.dev_bank.utils;

import com.bia.dev_bank.exception.BusinessRuleException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;

@UtilityClass
public class Installments {
  private static final BigDecimal CENT = new BigDecimal("0.01");

  /**
   * Splits a total into installments that add up to exactly that total. The cents left over by the
   * division go to the first installments: 100.00 in 3 becomes 33.34, 33.33 and 33.33.
   */
  public static List<BigDecimal> split(BigDecimal total, int count) {
    BigDecimal base = total.divide(BigDecimal.valueOf(count), 2, RoundingMode.DOWN);
    if (base.signum() <= 0) {
      throw new BusinessRuleException("O valor é baixo demais para esse número de parcelas");
    }
    int leftoverCents =
        total.subtract(base.multiply(BigDecimal.valueOf(count))).movePointRight(2).intValueExact();
    List<BigDecimal> parts = new ArrayList<>(count);
    for (int i = 0; i < count; i++) {
      parts.add(i < leftoverCents ? base.add(CENT) : base);
    }
    return parts;
  }
}

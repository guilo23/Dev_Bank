package com.bia.dev_bank.dto.payments;

import jakarta.validation.constraints.NotNull;
import java.time.YearMonth;

public record MonthRequest(@NotNull(message = "Informe o mês (AAAA-MM)") YearMonth month) {}

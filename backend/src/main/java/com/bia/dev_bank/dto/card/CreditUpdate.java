package com.bia.dev_bank.dto.card;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record CreditUpdate(
    @NotNull(message = "Informe o limite")
        @DecimalMin(value = "500.00", message = "O limite mínimo é R$ 500,00")
        @Digits(integer = 10, fraction = 2, message = "Use até duas casas decimais")
        BigDecimal cardLimit) {}

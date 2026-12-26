package com.bia.dev_bank.dto.account;

import com.bia.dev_bank.entity.enums.AccountType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** The initial balance is recorded as a first deposit. */
public record AccountRequest(
    @NotNull(message = "Escolha o tipo da conta") AccountType accountType,
    @NotNull(message = "Informe o depósito inicial")
        @DecimalMin(value = "0.00", message = "O depósito inicial não pode ser negativo")
        @Digits(integer = 10, fraction = 2, message = "Use até duas casas decimais")
        BigDecimal currentBalance) {}

package com.bia.dev_bank.dto.loan;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record LoanPaymentRequest(
    @NotBlank(message = "Escolha a conta que paga a parcela") String accountNumber,
    @NotNull(message = "Informe o valor")
        @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero")
        @Digits(integer = 10, fraction = 2, message = "Use até duas casas decimais")
        BigDecimal amount) {}

package com.bia.dev_bank.dto.payments;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Debit purchases are always paid at once, so they ignore the number of installments. */
public record CardPaymentsRequest(
    @NotBlank(message = "Informe o cartão") String cardNumber,
    @NotBlank(message = "Informe a descrição da compra")
        @Size(max = 100, message = "Use até 100 caracteres")
        String productName,
    @NotNull(message = "Informe o valor")
        @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero")
        @Digits(integer = 10, fraction = 2, message = "Use até duas casas decimais")
        BigDecimal totalBuying,
    @Min(value = 1, message = "O mínimo é 1 parcela")
        @Max(value = 24, message = "O máximo são 24 parcelas")
        int installmentNumber) {}

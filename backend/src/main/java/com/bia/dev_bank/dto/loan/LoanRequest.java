package com.bia.dev_bank.dto.loan;

import com.bia.dev_bank.entity.enums.LoanType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record LoanRequest(
    @NotBlank(message = "Escolha a conta que recebe o dinheiro") String accountNumber,
    @NotNull(message = "Informe o valor")
        @DecimalMin(value = "100.00", message = "O valor mínimo é R$ 100,00")
        @Digits(integer = 10, fraction = 2, message = "Use até duas casas decimais")
        BigDecimal loanAmount,
    @NotNull(message = "Informe a taxa")
        @DecimalMin(value = "0.00", message = "A taxa não pode ser negativa")
        @DecimalMax(value = "1.00", message = "A taxa máxima é 1.00 (100%)")
        @Digits(integer = 1, fraction = 4, message = "Use até quatro casas decimais")
        BigDecimal interestRate,
    @Min(value = 1, message = "O mínimo é 1 parcela")
        @Max(value = 120, message = "O máximo são 120 parcelas")
        int installments,
    @NotNull(message = "Escolha o tipo do empréstimo") LoanType loanType) {}

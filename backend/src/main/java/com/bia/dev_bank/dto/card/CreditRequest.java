package com.bia.dev_bank.dto.card;

import com.bia.dev_bank.entity.enums.CardType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** The limit is required for credit cards and ignored for debit cards. */
public record CreditRequest(
    @NotNull(message = "Escolha o tipo do cartão") CardType cardType,
    @DecimalMin(value = "500.00", message = "O limite mínimo é R$ 500,00")
        @Digits(integer = 10, fraction = 2, message = "Use até duas casas decimais")
        BigDecimal cardLimit) {}

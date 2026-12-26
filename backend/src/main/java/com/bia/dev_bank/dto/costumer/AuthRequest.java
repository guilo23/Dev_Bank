package com.bia.dev_bank.dto.costumer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AuthRequest(
    @NotBlank(message = "Email cannot be blank") @Email(message = "E-mail inválido") String email,
    @NotBlank(message = "Informe a senha") String password) {}

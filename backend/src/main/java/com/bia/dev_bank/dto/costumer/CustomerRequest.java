package com.bia.dev_bank.dto.costumer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
    @NotBlank(message = "Informe o nome") String name,
    @NotBlank(message = "Email is required") @Email(message = "E-mail inválido") String email,
    @NotBlank(message = "Informe a senha")
        @Size(min = 6, message = "A senha precisa de pelo menos 6 caracteres")
        String password,
    @NotBlank(message = "Informe a data de nascimento") String birthday,
    @NotBlank(message = "Informe o CPF")
        @Pattern(
            regexp = "\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}",
            message = "O CPF deve estar no formato 000.000.000-00")
        String CPF,
    @NotBlank(message = "Informe o celular")
        @Pattern(
            regexp = "\\d{10,11}",
            message = "O celular deve ter DDD e número, com 10 ou 11 dígitos")
        String phoneNumber) {}

package com.bia.dev_bank.controller;

import com.bia.dev_bank.config.SecurityConfig;
import com.bia.dev_bank.dto.transaction.TransactionRequest;
import com.bia.dev_bank.dto.transaction.TransactionResponse;
import com.bia.dev_bank.exception.BusinessRuleException;
import com.bia.dev_bank.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/bia/transactions")
@Tag(name = "Transaction", description = "Transfers and account statement")
@SecurityRequirement(name = SecurityConfig.SECURITY)
public class TransactionController {
  private static final int MAX_PAGE_SIZE = 100;

  private final TransactionService transactionService;

  @Operation(summary = "Transfer to another account")
  @PreAuthorize("@access.account(#originAccountNumber)")
  @PostMapping("/{originAccountNumber}")
  public TransactionResponse transfer(
      @RequestBody @Valid TransactionRequest request, @PathVariable String originAccountNumber) {
    return transactionService.transfer(request, originAccountNumber);
  }

  @Operation(summary = "Get a transaction")
  @PreAuthorize("@access.transaction(#id)")
  @GetMapping("/{id}")
  public TransactionResponse getTransaction(@PathVariable Long id) {
    return transactionService.getTransaction(id);
  }

  @Operation(summary = "List every movement of an account, newest first")
  @PreAuthorize("@access.account(#accountNumber)")
  @GetMapping("/account/{accountNumber}")
  public List<TransactionResponse> getStatement(@PathVariable String accountNumber) {
    return transactionService.getStatement(accountNumber);
  }

  @Operation(summary = "Page through the movements of an account, newest first")
  @PreAuthorize("@access.account(#accountNumber)")
  @GetMapping("/page")
  public PagedModel<TransactionResponse> getStatementPage(
      @RequestParam String accountNumber,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
      throw new BusinessRuleException("Página ou tamanho inválido");
    }
    return new PagedModel<>(
        transactionService.getStatement(accountNumber, PageRequest.of(page, size)));
  }
}

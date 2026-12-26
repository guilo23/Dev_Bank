package com.bia.dev_bank.controller;

import com.bia.dev_bank.config.SecurityConfig;
import com.bia.dev_bank.dto.transaction.TransactionRequest;
import com.bia.dev_bank.dto.transaction.TransactionResponse;
import com.bia.dev_bank.service.LoanPaymentsService;
import com.bia.dev_bank.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/bia/transactions")
@Validated
@Tag(name = "Transaction", description = "Endpoints for managing transactions and loan payments")
@SecurityRequirement(name = SecurityConfig.SECURITY)
public class TransactionController {
  private final TransactionService transactionService;
  private final LoanPaymentsService loanPaymentsService;

  @Operation(
      summary = "createTransaction",
      description = "Performs a transaction from the origin account to the target account")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Transaction completed successfully"),
    @ApiResponse(
        responseCode = "400",
        description = "Invalid transaction data",
        content = @Content),
    @ApiResponse(
        responseCode = "401",
        description = "Unauthorized - Invalid or missing authentication token"),
    @ApiResponse(
        responseCode = "403",
        description = "Forbidden - The user does not have permission to access this resource")
  })
  @PreAuthorize("@access.account(#originAccountNumber)")
  @PostMapping("/{originAccountNumber}")
  public ResponseEntity createTransaction(
      @RequestBody @Valid TransactionRequest request, @PathVariable String originAccountNumber) {
    var transaction = transactionService.createTransaction(request, originAccountNumber);
    return ResponseEntity.ok()
        .body(
            ":) congratulations transaction to "
                + transaction.receiverName()
                + " has been successful");
  }

  @Operation(
      summary = "getTransactionByID",
      description = "Retrieves all transactions linked to a specific account")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Transactions retrieved successfully"),
    @ApiResponse(
        responseCode = "401",
        description = "Unauthorized - Invalid or missing authentication token"),
    @ApiResponse(
        responseCode = "403",
        description = "Forbidden - The user does not have permission to access this resource")
  })
  @PreAuthorize("@access.transaction(#id)")
  @GetMapping("/{id}")
  public ResponseEntity getTransactionById(@PathVariable Long id) {
    var transaction = transactionService.getTransactionById(id);
    return ResponseEntity.ok().body(transaction);
  }

  @Operation(
      summary = "getTransactionsByAccountNumber",
      description = "Retrieves all transactions in the system")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "List of transactions retrieved successfully"),
    @ApiResponse(
        responseCode = "401",
        description = "Unauthorized - Invalid or missing authentication token"),
    @ApiResponse(
        responseCode = "403",
        description = "Forbidden - The user does not have permission to access this resource")
  })
  @PreAuthorize("@access.account(#accountNumber)")
  @GetMapping("/account/{accountNumber}")
  public ResponseEntity getTransactionsByAccountNumber(@PathVariable String accountNumber) {
    var transactions = transactionService.getTransactionByAccountNumber(accountNumber);
    return ResponseEntity.ok().body(transactions);
  }

  @Operation(
      summary = "transactionAddLoanPayments",
      description = "Adds a transaction as a loan payment")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Loan payment added successfully"),
    @ApiResponse(responseCode = "404", description = "Loan payment not found", content = @Content),
    @ApiResponse(
        responseCode = "401",
        description = "Unauthorized - Invalid or missing authentication token"),
    @ApiResponse(
        responseCode = "403",
        description = "Forbidden - The user does not have permission to access this resource")
  })
  @PreAuthorize(
      "@access.loanPayment(#loanPaymentsId) and @access.account(#request.destinyAccountNumber)")
  @PostMapping("/loanPayments/{loanPaymentsId}")
  public ResponseEntity transactionAddLoanPayments(
      @PathVariable Long loanPaymentsId, @RequestBody @Valid TransactionRequest request) {
    loanPaymentsService.addTransactionToLoanPayment(loanPaymentsId, request);
    return ResponseEntity.ok().body("payed");
  }

  @PreAuthorize("@access.account(#accountNumber)")
  @GetMapping("/page")
  public Page<TransactionResponse> getTransactionsByAccount(
      @RequestParam String accountNumber,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    Pageable pageable = PageRequest.of(page, size);
    return transactionService
        .getTransactionsForAccount(accountNumber, pageable)
        .map(TransactionResponse::new);
  }

  @PreAuthorize("@access.account(#accountNumber)")
  @GetMapping("/by-account")
  public List<TransactionResponse> getTransactionsByAccount(@RequestParam String accountNumber) {
    return transactionService.getAllTransactionsForAccount(accountNumber);
  }
}

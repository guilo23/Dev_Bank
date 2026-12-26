package com.bia.dev_bank.controller;

import com.bia.dev_bank.config.SecurityConfig;
import com.bia.dev_bank.dto.AmountRequest;
import com.bia.dev_bank.dto.account.AccountRequest;
import com.bia.dev_bank.dto.account.AccountResponse;
import com.bia.dev_bank.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/bia/account")
@Tag(name = "Account", description = "Accounts, deposits and withdrawals")
@SecurityRequirement(name = SecurityConfig.SECURITY)
public class AccountController {
  private final AccountService accountService;

  @Operation(summary = "Open an account")
  @PreAuthorize("@access.customer(#customerId)")
  @PostMapping("/{customerId}")
  @ResponseStatus(HttpStatus.CREATED)
  public AccountResponse createAccount(
      @RequestBody @Valid AccountRequest request, @PathVariable Long customerId) {
    return accountService.createAccount(request, customerId);
  }

  @Operation(summary = "Deposit")
  @PreAuthorize("@access.account(#accountNumber)")
  @PostMapping("/balanceIn/{accountNumber}")
  public AccountResponse deposit(
      @RequestBody @Valid AmountRequest request, @PathVariable String accountNumber) {
    return accountService.deposit(accountNumber, request.amount());
  }

  @Operation(summary = "Withdraw")
  @PreAuthorize("@access.account(#accountNumber)")
  @PostMapping("/balanceOut/{accountNumber}")
  public AccountResponse withdraw(
      @RequestBody @Valid AmountRequest request, @PathVariable String accountNumber) {
    return accountService.withdraw(accountNumber, request.amount());
  }

  @Operation(summary = "Get an account")
  @PreAuthorize("@access.account(#accountNumber)")
  @GetMapping("/{accountNumber}")
  public AccountResponse getAccount(@PathVariable String accountNumber) {
    return accountService.getAccount(accountNumber);
  }

  @Operation(summary = "List the accounts of a customer")
  @PreAuthorize("@access.customer(#customerId)")
  @GetMapping("/list/{customerId}")
  public List<AccountResponse> getAccountsByCustomer(@PathVariable Long customerId) {
    return accountService.getAccountsByCustomer(customerId);
  }

  @Operation(summary = "Delete an account that was never used")
  @PreAuthorize("@access.account(#accountNumber)")
  @DeleteMapping("/{accountNumber}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteAccount(@PathVariable String accountNumber) {
    accountService.deleteAccount(accountNumber);
  }
}

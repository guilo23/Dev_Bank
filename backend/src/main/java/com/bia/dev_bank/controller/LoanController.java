package com.bia.dev_bank.controller;

import com.bia.dev_bank.config.SecurityConfig;
import com.bia.dev_bank.dto.loan.LoanPaymentsResponse;
import com.bia.dev_bank.dto.loan.LoanRequest;
import com.bia.dev_bank.dto.loan.LoanResponse;
import com.bia.dev_bank.entity.CustomUserDetails;
import com.bia.dev_bank.service.LoanPaymentsService;
import com.bia.dev_bank.service.LoanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/bia/loans")
@Tag(name = "Loan", description = "Loans of the authenticated customer")
@SecurityRequirement(name = SecurityConfig.SECURITY)
public class LoanController {
  private final LoanService loanService;
  private final LoanPaymentsService loanPaymentsService;

  @Operation(
      summary = "Take a loan",
      description = "Credits the account and schedules the monthly installments")
  @PreAuthorize("@access.account(#request.accountNumber)")
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public LoanResponse createLoan(@RequestBody @Valid LoanRequest request) {
    return loanService.createLoan(request);
  }

  @Operation(summary = "List my loans")
  @PreAuthorize("isAuthenticated()")
  @GetMapping
  public List<LoanResponse> getMyLoans(@AuthenticationPrincipal CustomUserDetails customer) {
    return loanService.findLoansByCustomer(customer.getId());
  }

  @Operation(summary = "Get a loan")
  @PreAuthorize("@access.loan(#id)")
  @GetMapping("/{id}")
  public LoanResponse getLoan(@PathVariable Long id) {
    return loanService.findLoanById(id);
  }

  @Operation(summary = "List the installments of a loan")
  @PreAuthorize("@access.loan(#id)")
  @GetMapping("/{id}/payments")
  public List<LoanPaymentsResponse> getInstallments(@PathVariable Long id) {
    return loanPaymentsService.getInstallments(id);
  }
}

package com.bia.dev_bank.controller;

import com.bia.dev_bank.config.SecurityConfig;
import com.bia.dev_bank.dto.loan.LoanRequest;
import com.bia.dev_bank.dto.loan.LoanResponse;
import com.bia.dev_bank.entity.CustomUserDetails;
import com.bia.dev_bank.service.LoanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/bia/loans")
@RequiredArgsConstructor
@Tag(name = "Loan", description = "Endpoints for managing loans")
@SecurityRequirement(name = SecurityConfig.SECURITY)
public class LoanController {

  private final LoanService loanService;

  @Operation(summary = "createLoan", description = "Creates a new loan for a specific customer")
  @ApiResponses({
    @ApiResponse(responseCode = "201", description = "Loan created successfully"),
    @ApiResponse(responseCode = "400", description = "Invalid input data", content = @Content),
    @ApiResponse(
        responseCode = "401",
        description = "Unauthorized - Invalid or missing authentication token"),
    @ApiResponse(
        responseCode = "403",
        description = "Forbidden - The user does not have permission to access this resource")
  })
  @PreAuthorize("@access.customer(#customerId)")
  @PostMapping("/{customerId}")
  public ResponseEntity<LoanResponse> createLoan(
      @PathVariable Long customerId, @RequestBody @Valid LoanRequest loan) {
    var createdLoan = loanService.createLoan(loan, customerId);
    return ResponseEntity.status(HttpStatus.CREATED).body(createdLoan);
  }

  @Operation(
      summary = "getMyLoans",
      description = "Retrieves the loans of the authenticated customer")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "List of loans retrieved successfully"),
    @ApiResponse(
        responseCode = "401",
        description = "Unauthorized - Invalid or missing authentication token"),
    @ApiResponse(
        responseCode = "403",
        description = "Forbidden - The user does not have permission to access this resource")
  })
  @PreAuthorize("isAuthenticated()")
  @GetMapping
  public ResponseEntity<List<LoanResponse>> getAllLoans(
      @AuthenticationPrincipal CustomUserDetails customer) {
    return ResponseEntity.ok(loanService.findLoansByCustomer(customer.getId()));
  }

  @Operation(summary = "getLoanByID", description = "Retrieves loan details by loan ID")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Loan found"),
    @ApiResponse(responseCode = "404", description = "Loan not found", content = @Content),
    @ApiResponse(
        responseCode = "401",
        description = "Unauthorized - Invalid or missing authentication token"),
    @ApiResponse(
        responseCode = "403",
        description = "Forbidden - The user does not have permission to access this resource")
  })
  @PreAuthorize("@access.loan(#id)")
  @GetMapping("/{id}")
  public ResponseEntity<LoanResponse> getLoanById(@PathVariable Long id) {
    var loan = loanService.findLoanById(id);
    return ResponseEntity.ok().body(loan);
  }
}

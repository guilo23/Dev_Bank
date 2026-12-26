package com.bia.dev_bank.controller;

import com.bia.dev_bank.config.SecurityConfig;
import com.bia.dev_bank.dto.AmountRequest;
import com.bia.dev_bank.dto.loan.LoanPaymentRequest;
import com.bia.dev_bank.dto.loan.LoanPaymentsResponse;
import com.bia.dev_bank.dto.payments.CardPaymentsResponse;
import com.bia.dev_bank.service.CardPaymentsService;
import com.bia.dev_bank.service.LoanPaymentsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.YearMonth;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/bia/payments")
@Tag(name = "Payment", description = "Card and loan installments")
@SecurityRequirement(name = SecurityConfig.SECURITY)
public class PaymentController {
  private final LoanPaymentsService loanPaymentsService;
  private final CardPaymentsService cardPaymentsService;

  @Operation(summary = "List every installment of a card")
  @PreAuthorize("@access.card(#cardId)")
  @GetMapping("/card-payments")
  public List<CardPaymentsResponse> getCardInstallments(@RequestParam Long cardId) {
    return cardPaymentsService.getInstallmentsByCard(cardId);
  }

  @Operation(summary = "List the open installments of a month", description = "Month as yyyy-MM")
  @PreAuthorize("@access.card(#cardId)")
  @GetMapping("/billing/{cardId}")
  public List<CardPaymentsResponse> getBill(
      @PathVariable Long cardId, @RequestParam YearMonth month) {
    return cardPaymentsService.getBill(cardId, month);
  }

  @Operation(summary = "Get a card installment")
  @PreAuthorize("@access.cardPayment(#id)")
  @GetMapping("/card/{id}")
  public CardPaymentsResponse getCardInstallment(@PathVariable Long id) {
    return cardPaymentsService.getInstallment(id);
  }

  @Operation(summary = "Pay a card installment, fully or in part")
  @PreAuthorize("@access.cardPayment(#id)")
  @PostMapping("/card/{id}")
  public CardPaymentsResponse payCardInstallment(
      @PathVariable Long id, @RequestBody @Valid AmountRequest request) {
    return cardPaymentsService.payInstallment(id, request.amount());
  }

  @Operation(summary = "Get a loan installment")
  @PreAuthorize("@access.loanPayment(#id)")
  @GetMapping("/loan/{id}")
  public LoanPaymentsResponse getLoanInstallment(@PathVariable Long id) {
    return loanPaymentsService.getInstallment(id);
  }

  @Operation(summary = "Pay a loan installment, fully or in part")
  @PreAuthorize("@access.loanPayment(#id) and @access.account(#request.accountNumber)")
  @PostMapping("/loan/{id}")
  public LoanPaymentsResponse payLoanInstallment(
      @PathVariable Long id, @RequestBody @Valid LoanPaymentRequest request) {
    return loanPaymentsService.payInstallment(id, request);
  }
}

package com.bia.dev_bank.controller;

import com.bia.dev_bank.config.SecurityConfig;
import com.bia.dev_bank.dto.report.StatementResponse;
import com.bia.dev_bank.entity.enums.CardType;
import com.bia.dev_bank.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/bia/report")
@Tag(name = "Report", description = "Account and card reports. Money going out is negative")
@SecurityRequirement(name = SecurityConfig.SECURITY)
public class ReportController {
  private final ReportService reportService;

  @Operation(summary = "Every movement of an account")
  @PreAuthorize("@access.account(#accountNumber)")
  @GetMapping("/transaction/{accountNumber}")
  public List<StatementResponse> accountReport(@PathVariable String accountNumber) {
    return reportService.accountReport(accountNumber);
  }

  @Operation(summary = "Purchases of a debit card")
  @PreAuthorize("@access.cardNumber(#cardNumber)")
  @GetMapping("/debit/{cardNumber}")
  public List<StatementResponse> debitReport(@PathVariable String cardNumber) {
    return reportService.cardReport(cardNumber, CardType.DEBIT);
  }

  @Operation(summary = "Purchases of a credit card")
  @PreAuthorize("@access.cardNumber(#cardNumber)")
  @GetMapping("/credit/{cardNumber}")
  public List<StatementResponse> creditReport(@PathVariable String cardNumber) {
    return reportService.cardReport(cardNumber, CardType.CREDIT);
  }

  @Operation(summary = "Account movements and credit purchases together")
  @PreAuthorize("@access.account(#accountNumber)")
  @GetMapping("/all/{accountNumber}")
  public List<StatementResponse> fullReport(@PathVariable String accountNumber) {
    return reportService.fullReport(accountNumber);
  }
}

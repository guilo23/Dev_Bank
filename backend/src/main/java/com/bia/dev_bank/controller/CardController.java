package com.bia.dev_bank.controller;

import com.bia.dev_bank.config.SecurityConfig;
import com.bia.dev_bank.dto.AmountRequest;
import com.bia.dev_bank.dto.card.CardResponse;
import com.bia.dev_bank.dto.card.CreditRequest;
import com.bia.dev_bank.dto.card.CreditUpdate;
import com.bia.dev_bank.dto.payments.CardPaymentsRequest;
import com.bia.dev_bank.dto.payments.CardPaymentsResponse;
import com.bia.dev_bank.dto.payments.MonthRequest;
import com.bia.dev_bank.service.CardPaymentsService;
import com.bia.dev_bank.service.CardService;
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
@RequestMapping("/bia/cards")
@Tag(name = "Card", description = "Cards, purchases and bill payment")
@SecurityRequirement(name = SecurityConfig.SECURITY)
public class CardController {
  private final CardService cardService;
  private final CardPaymentsService cardPaymentsService;

  @Operation(summary = "Request a card for an account")
  @PreAuthorize("@access.account(#accountNumber)")
  @PostMapping("/add/{accountNumber}")
  @ResponseStatus(HttpStatus.CREATED)
  public CardResponse createCard(
      @RequestBody @Valid CreditRequest request, @PathVariable String accountNumber) {
    return cardService.createCard(request, accountNumber);
  }

  @Operation(summary = "Buy with a credit card", description = "Returns the first installment")
  @PreAuthorize("@access.cardNumber(#request.cardNumber)")
  @PostMapping("/credit")
  public CardPaymentsResponse buyWithCredit(@RequestBody @Valid CardPaymentsRequest request) {
    return cardService.buyWithCredit(request);
  }

  @Operation(summary = "Buy with a debit card", description = "Debits the account immediately")
  @PreAuthorize("@access.cardNumber(#request.cardNumber)")
  @PostMapping("/debit")
  public CardPaymentsResponse buyWithDebit(@RequestBody @Valid CardPaymentsRequest request) {
    return cardService.buyWithDebit(request);
  }

  @Operation(summary = "Pay every open installment of a month")
  @PreAuthorize("@access.card(#cardId)")
  @PostMapping("/credit/{cardId}")
  public List<CardPaymentsResponse> payBill(
      @PathVariable Long cardId, @RequestBody @Valid MonthRequest request) {
    return cardPaymentsService.payBill(cardId, request.month());
  }

  @Operation(summary = "Get a card")
  @PreAuthorize("@access.card(#cardId)")
  @GetMapping("/{cardId}")
  public CardResponse getCard(@PathVariable Long cardId) {
    return cardService.getCard(cardId);
  }

  @Operation(summary = "List the cards of an account")
  @PreAuthorize("@access.account(#accountNumber)")
  @GetMapping("/list/{accountNumber}")
  public List<CardResponse> getCardsByAccount(@PathVariable String accountNumber) {
    return cardService.getCardsByAccount(accountNumber);
  }

  @Operation(summary = "Increase the limit of a credit card by an amount")
  @PreAuthorize("@access.card(#cardId)")
  @PatchMapping("/{cardId}/limit")
  public CardResponse increaseLimit(
      @PathVariable Long cardId, @RequestBody @Valid AmountRequest request) {
    return cardService.increaseLimit(cardId, request.amount());
  }

  @Operation(summary = "Set the limit of a credit card")
  @PreAuthorize("@access.card(#cardId)")
  @PutMapping("/{cardId}")
  public CardResponse updateLimit(
      @PathVariable Long cardId, @RequestBody @Valid CreditUpdate request) {
    return cardService.updateLimit(cardId, request.cardLimit());
  }

  @Operation(summary = "Delete a card that was never used")
  @PreAuthorize("@access.card(#cardId)")
  @DeleteMapping("/{cardId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteCard(@PathVariable Long cardId) {
    cardService.deleteCard(cardId);
  }
}

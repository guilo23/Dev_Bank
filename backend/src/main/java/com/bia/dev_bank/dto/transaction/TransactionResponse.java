package com.bia.dev_bank.dto.transaction;

import com.bia.dev_bank.entity.Account;
import com.bia.dev_bank.entity.Transaction;
import com.bia.dev_bank.entity.enums.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;

/** The origin or the destiny is null when the money came from, or went to, outside an account. */
public record TransactionResponse(
    Long id,
    TransactionType type,
    BigDecimal amount,
    String description,
    String originAccountNumber,
    String senderName,
    String destinyAccountNumber,
    String receiverName,
    LocalDate transactionDate) {
  public TransactionResponse(Transaction transaction) {
    this(
        transaction.getId(),
        transaction.getType(),
        transaction.getAmount(),
        transaction.getDescription(),
        number(transaction.getOriginAccount()),
        owner(transaction.getOriginAccount()),
        number(transaction.getDestinyAccount()),
        owner(transaction.getDestinyAccount()),
        transaction.getTransactionDate());
  }

  private static String number(Account account) {
    return account == null ? null : account.getAccountNumber();
  }

  private static String owner(Account account) {
    return account == null ? null : account.getCustomer().getName();
  }
}

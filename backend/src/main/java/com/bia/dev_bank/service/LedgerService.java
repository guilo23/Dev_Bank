package com.bia.dev_bank.service;

import com.bia.dev_bank.entity.Account;
import com.bia.dev_bank.entity.Transaction;
import com.bia.dev_bank.repository.AccountRepository;
import com.bia.dev_bank.repository.TransactionRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The only place that moves money. A balance never changes without a ledger entry, so the balance
 * of an account always equals what came in minus what went out.
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class LedgerService {
  private final AccountRepository accountRepository;
  private final TransactionRepository transactionRepository;

  /**
   * Locks the account until the transaction ends. Every operation on an account, its cards and its
   * installments starts here, which makes them run one at a time.
   */
  public Account lock(String accountNumber) {
    return accountRepository
        .findForUpdate(accountNumber)
        .orElseThrow(() -> new EntityNotFoundException("Conta não encontrada"));
  }

  /** Applies the entry to the balances of its (already locked) accounts and records it. */
  public Transaction post(Transaction entry) {
    if (entry.getOriginAccount() != null) {
      entry.getOriginAccount().debit(entry.getAmount());
    }
    if (entry.getDestinyAccount() != null) {
      entry.getDestinyAccount().credit(entry.getAmount());
    }
    entry.setTransactionDate(LocalDate.now());
    return transactionRepository.save(entry);
  }
}

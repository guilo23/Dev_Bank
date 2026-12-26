package com.bia.dev_bank.service;

import com.bia.dev_bank.dto.transaction.TransactionRequest;
import com.bia.dev_bank.dto.transaction.TransactionResponse;
import com.bia.dev_bank.entity.Transaction;
import com.bia.dev_bank.entity.enums.TransactionType;
import com.bia.dev_bank.exception.BusinessRuleException;
import com.bia.dev_bank.repository.TransactionRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TransactionService {
  private final TransactionRepository transactionRepository;
  private final LedgerService ledger;

  @Transactional
  public TransactionResponse transfer(TransactionRequest request, String originNumber) {
    String destinyNumber = request.destinyAccountNumber();
    if (originNumber.equals(destinyNumber)) {
      throw new BusinessRuleException("A conta de destino deve ser diferente da de origem");
    }
    // Always lock in the same order: opposite transfers at the same time cannot deadlock.
    boolean originFirst = originNumber.compareTo(destinyNumber) < 0;
    var first = ledger.lock(originFirst ? originNumber : destinyNumber);
    var second = ledger.lock(originFirst ? destinyNumber : originNumber);

    var entry =
        ledger.post(
            Transaction.builder()
                .type(TransactionType.TRANSFER)
                .description("Transferência")
                .amount(request.amount())
                .originAccount(originFirst ? first : second)
                .destinyAccount(originFirst ? second : first)
                .build());
    return new TransactionResponse(entry);
  }

  public TransactionResponse getTransaction(Long id) {
    return transactionRepository
        .findById(id)
        .map(TransactionResponse::new)
        .orElseThrow(() -> new EntityNotFoundException("Transação não encontrada"));
  }

  public Page<TransactionResponse> getStatement(String accountNumber, Pageable pageable) {
    return transactionRepository
        .findStatement(accountNumber, pageable)
        .map(TransactionResponse::new);
  }

  public List<TransactionResponse> getStatement(String accountNumber) {
    return getStatement(accountNumber, Pageable.unpaged()).getContent();
  }
}

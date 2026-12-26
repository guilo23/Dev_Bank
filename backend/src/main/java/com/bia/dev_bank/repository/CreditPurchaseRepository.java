package com.bia.dev_bank.repository;

import com.bia.dev_bank.entity.CreditPurchase;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreditPurchaseRepository extends JpaRepository<CreditPurchase, Long> {
  List<CreditPurchase> findByCardIdOrderByIdDesc(Long cardId);
}

package com.bia.dev_bank.repository;

import com.bia.dev_bank.entity.Loan;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanRepository extends JpaRepository<Loan, Long> {
  List<Loan> findByCustomerIdOrderByIdDesc(Long customerId);

  boolean existsByCustomerId(Long customerId);

  boolean existsByIdAndCustomerId(Long id, Long customerId);
}

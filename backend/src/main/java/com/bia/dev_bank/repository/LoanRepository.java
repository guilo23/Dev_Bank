package com.bia.dev_bank.repository;

import com.bia.dev_bank.entity.Loan;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LoanRepository extends JpaRepository<Loan, Long> {

  boolean existsByIdAndCustomerId(Long id, Long customerId);

  List<Loan> findByCustomerId(Long customerId);
}

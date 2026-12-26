package com.bia.dev_bank.service;

import com.bia.dev_bank.dto.costumer.CustomerRequest;
import com.bia.dev_bank.dto.costumer.CustomerResponse;
import com.bia.dev_bank.dto.costumer.CustomerUpdate;
import com.bia.dev_bank.entity.Customer;
import com.bia.dev_bank.exception.BusinessRuleException;
import com.bia.dev_bank.repository.AccountRepository;
import com.bia.dev_bank.repository.CustomerRepository;
import com.bia.dev_bank.repository.LoanRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerService {
  private final CustomerRepository customerRepository;
  private final AccountRepository accountRepository;
  private final LoanRepository loanRepository;
  private final PasswordEncoder passwordEncoder;

  public CustomerResponse createCustomer(CustomerRequest request) {
    var customer =
        new Customer(
            null,
            request.name(),
            request.email(),
            passwordEncoder.encode(request.password()),
            "USER",
            request.birthday(),
            request.CPF(),
            request.phoneNumber());
    customerRepository.save(customer);
    return new CustomerResponse(
        customer.getId(),
        customer.getName(),
        customer.getEmail(),
        customer.getCPF(),
        customer.getPhoneNumber());
  }

  public CustomerResponse getCostumerById(Long costumerId) {
    var customer =
        customerRepository
            .findById(costumerId)
            .orElseThrow(() -> new EntityNotFoundException("Cliente não encontrado"));

    return new CustomerResponse(
        customer.getId(),
        customer.getName(),
        customer.getEmail(),
        customer.getCPF(),
        customer.getPhoneNumber());
  }

  public CustomerResponse customerUpdate(Long id, CustomerUpdate update) {
    var customer =
        customerRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Cliente não encontrado"));
    customer.setEmail(update.email());
    customer.setPassword(passwordEncoder.encode(update.password()));
    customer.setPhoneNumber(update.phoneNumber());
    customerRepository.save(customer);

    return new CustomerResponse(
        customer.getId(),
        customer.getName(),
        customer.getEmail(),
        customer.getCPF(),
        customer.getPhoneNumber());
  }

  @Transactional
  public void customerDelete(Long id) {
    if (accountRepository.existsByCustomerId(id) || loanRepository.existsByCustomerId(id)) {
      throw new BusinessRuleException("Clientes com contas ou empréstimos não podem ser excluídos");
    }
    customerRepository.deleteById(id);
  }
}

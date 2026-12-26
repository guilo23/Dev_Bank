package com.bia.dev_bank.exception;

/** A well-formed request that the bank refuses, such as spending more than the balance. */
public class BusinessRuleException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  public BusinessRuleException(String message) {
    super(message);
  }
}

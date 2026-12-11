package com.paidych.lab.exception;

public class ConstraintViolationException extends DataAccessException {

  private static final long serialVersionUID = 1L;

  public ConstraintViolationException(String message, Throwable cause) {
    super(message, cause);
  }
}

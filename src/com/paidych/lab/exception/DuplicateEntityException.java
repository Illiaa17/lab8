package com.paidych.lab.exception;

public class DuplicateEntityException extends DataAccessException {

  private static final long serialVersionUID = 1L;

  public DuplicateEntityException(String message, Throwable cause) {
    super(message, cause);
  }
}

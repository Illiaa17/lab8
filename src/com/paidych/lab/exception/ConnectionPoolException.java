package com.paidych.lab.exception;

public class ConnectionPoolException extends DataAccessException {

  private static final long serialVersionUID = 1L;

  public ConnectionPoolException(String message) {
    super(message);
  }

  public ConnectionPoolException(String message, Throwable cause) {
    super(message, cause);
  }
}

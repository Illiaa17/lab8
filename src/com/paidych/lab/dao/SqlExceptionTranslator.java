package com.paidych.lab.dao;

import com.paidych.lab.exception.ConstraintViolationException;
import com.paidych.lab.exception.DataAccessException;
import com.paidych.lab.exception.DuplicateEntityException;
import java.sql.SQLException;


final class SqlExceptionTranslator {

  private static final String UNIQUE_VIOLATION = "23505";
  private static final String INTEGRITY_CLASS = "23";

  private SqlExceptionTranslator() {}

  static DataAccessException translate(String message, SQLException e) {
    String state = e.getSQLState();
    if (UNIQUE_VIOLATION.equals(state)) {
      return new DuplicateEntityException(message + ": value must be unique", e);
    }
    if (state != null && state.startsWith(INTEGRITY_CLASS)) {
      return new ConstraintViolationException(message + ": constraint violated", e);
    }
    return new DataAccessException(message, e);
  }
}

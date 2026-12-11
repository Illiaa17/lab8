package com.paidych.lab.exception;

public class EntityNotFoundException extends DataAccessException {

  private static final long serialVersionUID = 1L;

  public EntityNotFoundException(String entityName, long id) {
    super(entityName + " with id=" + id + " was not found");
  }
}

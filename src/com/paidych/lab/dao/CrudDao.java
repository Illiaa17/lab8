package com.paidych.lab.dao;

import java.util.List;

public interface CrudDao<T> {

  T insert(T entity);

  T findById(long id);

  List<T> findAll();

  void update(T entity);

  void delete(long id);
}

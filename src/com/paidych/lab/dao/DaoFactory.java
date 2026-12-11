package com.paidych.lab.dao;

public final class DaoFactory {

  private DaoFactory() {}

  public static CategoryDao getCategoryDao() {
    return JdbcCategoryDao.getInstance();
  }

  public static SouvenirDao getSouvenirDao() {
    return JdbcSouvenirDao.getInstance();
  }
}

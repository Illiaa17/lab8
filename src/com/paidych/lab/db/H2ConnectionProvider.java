package com.paidych.lab.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class H2ConnectionProvider implements ConnectionProvider {

  public static final String DEFAULT_URL = "jdbc:h2:./souvenir_shop";

  private static final String DEFAULT_USER = "sa";
  private static final String DEFAULT_PASSWORD = "";

  private final String url;
  private final String user;
  private final String password;

  public H2ConnectionProvider() {
    this(DEFAULT_URL, DEFAULT_USER, DEFAULT_PASSWORD);
  }

  public H2ConnectionProvider(String url, String user, String password) {
    this.url = url;
    this.user = user;
    this.password = password;
  }

  @Override
  public Connection getConnection() throws SQLException {
    return DriverManager.getConnection(url, user, password);
  }
}

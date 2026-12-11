package com.paidych.lab.db;

import com.paidych.lab.exception.DataAccessException;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public final class SchemaInitializer {

  private static final String CREATE_CATEGORIES =
      "CREATE TABLE IF NOT EXISTS categories ("
          + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
          + "name VARCHAR(100) NOT NULL UNIQUE, "
          + "description VARCHAR(255) NOT NULL)";

  private static final String CREATE_SOUVENIRS =
      "CREATE TABLE IF NOT EXISTS souvenirs ("
          + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
          + "name VARCHAR(150) NOT NULL, "
          + "price DECIMAL(10, 2) NOT NULL CHECK (price >= 0), "
          + "quantity INT NOT NULL CHECK (quantity >= 0), "
          + "added_on DATE NOT NULL, "
          + "category_id BIGINT NOT NULL, "
          + "CONSTRAINT fk_souvenir_category FOREIGN KEY (category_id) "
          + "REFERENCES categories (id))";

  private static final String DROP_SOUVENIRS = "DROP TABLE IF EXISTS souvenirs";
  private static final String DROP_CATEGORIES = "DROP TABLE IF EXISTS categories";

  private final ConnectionProvider connectionProvider;

  public SchemaInitializer(ConnectionProvider connectionProvider) {
    this.connectionProvider = connectionProvider;
  }

  public void createTables() {
    execute(CREATE_CATEGORIES, CREATE_SOUVENIRS);
  }

  public void dropTables() {
    execute(DROP_SOUVENIRS, DROP_CATEGORIES);
  }

  private void execute(String... statements) {
    try (Connection connection = connectionProvider.getConnection();
        Statement statement = connection.createStatement()) {
      for (String sql : statements) {
        statement.executeUpdate(sql);
      }
    } catch (SQLException e) {
      throw new DataAccessException("Failed to change database schema", e);
    }
  }
}

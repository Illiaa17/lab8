package com.paidych.lab.dao;

import com.paidych.lab.db.ConnectionPool;
import com.paidych.lab.db.ConnectionProvider;
import com.paidych.lab.exception.DataAccessException;
import com.paidych.lab.exception.EntityNotFoundException;
import com.paidych.lab.model.Category;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class JdbcCategoryDao implements CategoryDao {

  private static final String ENTITY = "Category";
  private static final String SELECT = "SELECT id, name, description FROM categories";
  private static final String SELECT_ALL = SELECT + " ORDER BY id";
  private static final String SELECT_BY_ID = SELECT + " WHERE id = ?";
  private static final String SELECT_BY_NAME = SELECT + " WHERE name = ?";
  private static final String INSERT = "INSERT INTO categories (name, description) VALUES (?, ?)";
  private static final String UPDATE =
      "UPDATE categories SET name = ?, description = ? WHERE id = ?";
  private static final String DELETE = "DELETE FROM categories WHERE id = ?";

  private final ConnectionProvider connectionProvider;

  private JdbcCategoryDao(ConnectionProvider connectionProvider) {
    this.connectionProvider = connectionProvider;
  }

  static JdbcCategoryDao getInstance() {
    return Holder.INSTANCE;
  }

  private static final class Holder {
    private static final JdbcCategoryDao INSTANCE =
        new JdbcCategoryDao(ConnectionPool.getInstance());
  }

  @Override
  public Category insert(Category category) {
    try (Connection connection = connectionProvider.getConnection();
        PreparedStatement statement =
            connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
      statement.setString(1, category.getName());
      statement.setString(2, category.getDescription());
      statement.executeUpdate();
      try (ResultSet keys = statement.getGeneratedKeys()) {
        if (keys.next()) {
          return category.withId(keys.getLong(1));
        }
      }
    } catch (SQLException e) {
      throw SqlExceptionTranslator.translate(
          "Failed to insert category: " + category.getName(), e);
    }
    throw new DataAccessException("Database did not return id for: " + category.getName());
  }

  @Override
  public Category findById(long id) {
    List<Category> found = select(SELECT_BY_ID, id);
    if (found.isEmpty()) {
      throw new EntityNotFoundException(ENTITY, id);
    }
    return found.get(0);
  }

  @Override
  public Optional<Category> findByName(String name) {
    List<Category> found = select(SELECT_BY_NAME, name);
    return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
  }

  @Override
  public List<Category> findAll() {
    return select(SELECT_ALL);
  }

  @Override
  public void update(Category category) {
    try (Connection connection = connectionProvider.getConnection();
        PreparedStatement statement = connection.prepareStatement(UPDATE)) {
      statement.setString(1, category.getName());
      statement.setString(2, category.getDescription());
      statement.setLong(3, category.getId());
      if (statement.executeUpdate() == 0) {
        throw new EntityNotFoundException(ENTITY, category.getId());
      }
    } catch (SQLException e) {
      throw SqlExceptionTranslator.translate(
          "Failed to update category id=" + category.getId(), e);
    }
  }

  @Override
  public void delete(long id) {
    try (Connection connection = connectionProvider.getConnection();
        PreparedStatement statement = connection.prepareStatement(DELETE)) {
      statement.setLong(1, id);
      if (statement.executeUpdate() == 0) {
        throw new EntityNotFoundException(ENTITY, id);
      }
    } catch (SQLException e) {
      throw SqlExceptionTranslator.translate("Failed to delete category id=" + id, e);
    }
  }

  private List<Category> select(String sql, Object... parameters) {
    try (Connection connection = connectionProvider.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      for (int i = 0; i < parameters.length; i++) {
        statement.setObject(i + 1, parameters[i]);
      }
      try (ResultSet resultSet = statement.executeQuery()) {
        List<Category> categories = new ArrayList<>();
        while (resultSet.next()) {
          categories.add(mapRow(resultSet));
        }
        return categories;
      }
    } catch (SQLException e) {
      throw SqlExceptionTranslator.translate("Failed to select categories", e);
    }
  }

  private static Category mapRow(ResultSet resultSet) throws SQLException {
    return Category.builder()
        .name(resultSet.getString("name"))
        .description(resultSet.getString("description"))
        .id(resultSet.getLong("id"))
        .build();
  }
}

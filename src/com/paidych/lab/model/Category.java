package com.paidych.lab.model;

import com.paidych.lab.exception.ValidationException;
import java.util.Objects;


public final class Category {

  public static final long NEW_ID = 0;

  private final long id;
  private final String name;
  private final String description;

  private Category(Builder builder) {
    this.id = builder.id;
    this.name = builder.name;
    this.description = builder.description;
  }

  public static NameStep builder() {
    return new Builder();
  }

  public Category withId(long newId) {
    return builder().name(name).description(description).id(newId).build();
  }

  public long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof Category)) {
      return false;
    }
    Category that = (Category) other;
    return id == that.id
        && Objects.equals(name, that.name)
        && Objects.equals(description, that.description);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, name, description);
  }

  @Override
  public String toString() {
    return "Category[id=" + id + ", name=" + name + ", description=" + description + "]";
  }

  public interface NameStep {
    BuildStep name(String name);
  }

  public interface BuildStep {
    BuildStep description(String description);

    BuildStep id(long id);

    Category build();
  }

  private static final class Builder implements NameStep, BuildStep {

    private long id = NEW_ID;
    private String name;
    private String description = "";

    @Override
    public BuildStep name(String name) {
      this.name = name;
      return this;
    }

    @Override
    public BuildStep description(String description) {
      this.description = description == null ? "" : description;
      return this;
    }

    @Override
    public BuildStep id(long id) {
      this.id = id;
      return this;
    }

    @Override
    public Category build() {
      if (name == null || name.isBlank()) {
        throw new ValidationException("Category name must not be blank");
      }
      return new Category(this);
    }
  }
}

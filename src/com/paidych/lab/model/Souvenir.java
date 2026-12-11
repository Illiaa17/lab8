package com.paidych.lab.model;

import com.paidych.lab.exception.ValidationException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;


public final class Souvenir {

  public static final long NEW_ID = 0;

  private final long id;
  private final String name;
  private final BigDecimal price;
  private final int quantity;
  private final LocalDate addedOn;
  private final long categoryId;

  private Souvenir(Builder builder) {
    this.id = builder.id;
    this.name = builder.name;
    this.price = builder.price;
    this.quantity = builder.quantity;
    this.addedOn = builder.addedOn;
    this.categoryId = builder.categoryId;
  }

  public static NameStep builder() {
    return new Builder();
  }

  public Souvenir withId(long newId) {
    return builder()
        .name(name)
        .price(price)
        .quantity(quantity)
        .addedOn(addedOn)
        .categoryId(categoryId)
        .id(newId)
        .build();
  }

  public long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public BigDecimal getPrice() {
    return price;
  }

  public int getQuantity() {
    return quantity;
  }

  public LocalDate getAddedOn() {
    return addedOn;
  }

  public long getCategoryId() {
    return categoryId;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof Souvenir)) {
      return false;
    }
    Souvenir that = (Souvenir) other;
    return id == that.id
        && quantity == that.quantity
        && categoryId == that.categoryId
        && Objects.equals(name, that.name)
        && Objects.equals(price, that.price)
        && Objects.equals(addedOn, that.addedOn);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, name, price, quantity, addedOn, categoryId);
  }

  @Override
  public String toString() {
    return "Souvenir[id=" + id + ", name=" + name + ", price=" + price
        + ", quantity=" + quantity + ", addedOn=" + addedOn
        + ", categoryId=" + categoryId + "]";
  }

  public interface NameStep {
    PriceStep name(String name);
  }

  public interface PriceStep {
    QuantityStep price(BigDecimal price);
  }

  public interface QuantityStep {
    AddedOnStep quantity(int quantity);
  }

  public interface AddedOnStep {
    CategoryStep addedOn(LocalDate addedOn);
  }

  public interface CategoryStep {
    BuildStep categoryId(long categoryId);
  }

  public interface BuildStep {
    BuildStep id(long id);

    Souvenir build();
  }

  private static final class Builder
      implements NameStep, PriceStep, QuantityStep, AddedOnStep, CategoryStep, BuildStep {

    private long id = NEW_ID;
    private String name;
    private BigDecimal price;
    private int quantity;
    private LocalDate addedOn;
    private long categoryId;

    @Override
    public PriceStep name(String name) {
      this.name = name;
      return this;
    }

    @Override
    public QuantityStep price(BigDecimal price) {
      this.price = price;
      return this;
    }

    @Override
    public AddedOnStep quantity(int quantity) {
      this.quantity = quantity;
      return this;
    }

    @Override
    public CategoryStep addedOn(LocalDate addedOn) {
      this.addedOn = addedOn;
      return this;
    }

    @Override
    public BuildStep categoryId(long categoryId) {
      this.categoryId = categoryId;
      return this;
    }

    @Override
    public BuildStep id(long id) {
      this.id = id;
      return this;
    }

    @Override
    public Souvenir build() {
      if (name == null || name.isBlank()) {
        throw new ValidationException("Souvenir name must not be blank");
      }
      if (price == null || price.signum() < 0) {
        throw new ValidationException("Souvenir price must not be negative");
      }
      if (quantity < 0) {
        throw new ValidationException("Souvenir quantity must not be negative");
      }
      if (addedOn == null) {
        throw new ValidationException("Souvenir addedOn must not be null");
      }
      if (categoryId <= 0) {
        throw new ValidationException("Souvenir must belong to a category");
      }
      price = price.setScale(2, RoundingMode.HALF_UP);
      return new Souvenir(this);
    }
  }
}

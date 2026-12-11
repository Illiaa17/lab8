package com.paidych.lab.test;

import com.paidych.lab.dao.CategoryDao;
import com.paidych.lab.dao.DaoFactory;
import com.paidych.lab.dao.SouvenirDao;
import com.paidych.lab.db.ConnectionPool;
import com.paidych.lab.db.H2ConnectionProvider;
import com.paidych.lab.db.SchemaInitializer;
import com.paidych.lab.exception.ConnectionPoolException;
import com.paidych.lab.exception.ConstraintViolationException;
import com.paidych.lab.exception.DuplicateEntityException;
import com.paidych.lab.exception.EntityNotFoundException;
import com.paidych.lab.exception.ValidationException;
import com.paidych.lab.model.Category;
import com.paidych.lab.model.Souvenir;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;


public final class PersistenceLayerTest {

  private static final LocalDate TEST_DATE = LocalDate.of(2026, 12, 11);

  private PersistenceLayerTest() {}

  public static void main(String[] args) throws SQLException {
    System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));

    ConnectionPool pool = ConnectionPool.getInstance();
    try {
      testPool(pool);

      SchemaInitializer schema = new SchemaInitializer(pool);
      schema.dropTables();
      schema.createTables();
      System.out.println("Таблиці categories і souvenirs створено.");

      testEntitiesAndBuilder();
      testFactoryAndSingleton();

      CategoryDao categoryDao = DaoFactory.getCategoryDao();
      SouvenirDao souvenirDao = DaoFactory.getSouvenirDao();
      testCategoryCrud(categoryDao);
      testSouvenirCrud(categoryDao, souvenirDao);
      testConstraints(categoryDao, souvenirDao);

      printTitle("Пул після всіх операцій");
      check(pool.getAvailableCount() == pool.getSize(),
          "Усі " + pool.getSize() + " з'єднання повернулись у пул");
      testPoolExhaustion();
    } finally {
      pool.shutdown();
    }

    System.out.println();
    System.out.println("=== Усі перевірки пройдено успішно ===");
  }

  private static void testPool(ConnectionPool pool) throws SQLException {
    printTitle("Пул з'єднань (Object Pool)");
    check(pool.getSize() == ConnectionPool.DEFAULT_SIZE,
        "Пул створив " + pool.getSize() + " з'єднання");
    try (Connection connection = pool.getConnection()) {
      check(connection.isValid(2), "Базу даних підключено через пул");
      check(pool.getAvailableCount() == pool.getSize() - 1,
          "Одне з'єднання видано, вільних: " + pool.getAvailableCount());
    }
    check(pool.getAvailableCount() == pool.getSize(),
        "close() повернув з'єднання в пул, вільних: " + pool.getAvailableCount());
  }

  private static void testEntitiesAndBuilder() {
    printTitle("Незмінні сутності та Builder");

    Category draft = Category.builder().name("Тест").description("Опис").build();
    Category saved = draft.withId(42);
    check(draft.getId() == Category.NEW_ID && saved.getId() == 42,
        "withId() повертає нову копію, оригінал не змінюється");
    check(!draft.equals(saved) && draft.getName().equals(saved.getName()),
        "Копія відрізняється лише id");
    check(allFieldsFinal(Category.class) && allFieldsFinal(Souvenir.class),
        "Усі поля Category і Souvenir мають модифікатор final");

    expectFailure(
        () -> Category.builder().name("   ").build(),
        ValidationException.class,
        "Builder відхилив категорію з порожньою назвою");
    expectFailure(
        () -> Souvenir.builder().name("Сувенір").price(new BigDecimal("-1")).quantity(1)
            .addedOn(TEST_DATE).categoryId(1).build(),
        ValidationException.class,
        "Builder відхилив сувенір з від'ємною ціною");
  }

  private static void testFactoryAndSingleton() {
    printTitle("Фабрика та Singleton");
    check(DaoFactory.getCategoryDao() == DaoFactory.getCategoryDao(),
        "CategoryDao: фабрика щоразу повертає той самий об'єкт");
    check(DaoFactory.getSouvenirDao() == DaoFactory.getSouvenirDao(),
        "SouvenirDao: фабрика щоразу повертає той самий об'єкт");
  }

  private static void testCategoryCrud(CategoryDao categoryDao) {
    printTitle("CRUD для категорій");

    Category magnets = categoryDao.insert(newCategory("Магніти", "Магніти на холодильник"));
    categoryDao.insert(newCategory("Кружки", "Керамічні кружки з символікою"));
    categoryDao.insert(newCategory("Футболки", "Футболки з принтами міст"));
    Category postcards = categoryDao.insert(newCategory("Листівки", "Паперові листівки"));
    check(magnets.getId() > 0, "INSERT: база призначила id=" + magnets.getId());

    List<Category> all = categoryDao.findAll();
    printAll(all);
    check(all.size() == 4, "SELECT (всі): знайдено 4 категорії");
    check(categoryDao.findById(magnets.getId()).equals(magnets),
        "SELECT (за id): отримано ту саму категорію");
    check(categoryDao.findByName("Листівки").isPresent(), "SELECT (за назвою): знайдено");

    categoryDao.update(
        Category.builder().name("Магніти").description("Магніти з видами Ужгорода")
            .id(magnets.getId()).build());
    check(categoryDao.findById(magnets.getId()).getDescription()
            .equals("Магніти з видами Ужгорода"),
        "UPDATE: зміни збережено в базі");

    categoryDao.delete(postcards.getId());
    check(categoryDao.findAll().size() == 3, "DELETE: категорію видалено");

    expectFailure(
        () -> categoryDao.findById(9999),
        EntityNotFoundException.class,
        "SELECT (за id): неіснуючий id дає EntityNotFoundException");
    expectFailure(
        () -> categoryDao.update(Category.builder().name("Немає").id(9999).build()),
        EntityNotFoundException.class,
        "UPDATE: неіснуючий id дає EntityNotFoundException");
    expectFailure(
        () -> categoryDao.delete(postcards.getId()),
        EntityNotFoundException.class,
        "DELETE: повторне видалення дає EntityNotFoundException");
  }

  private static void testSouvenirCrud(CategoryDao categoryDao, SouvenirDao souvenirDao) {
    printTitle("CRUD для сувенірів");

    long magnetsId = categoryDao.findByName("Магніти").orElseThrow().getId();
    long mugsId = categoryDao.findByName("Кружки").orElseThrow().getId();
    long shirtsId = categoryDao.findByName("Футболки").orElseThrow().getId();

    Souvenir castle = souvenirDao.insert(
        newSouvenir("Магніт «Ужгородський замок»", "85", 40, magnetsId));
    souvenirDao.insert(newSouvenir("Магніт «Дерев'яна церква»", "90.50", 25, magnetsId));
    souvenirDao.insert(newSouvenir("Кружка «Закарпаття»", "220", 15, mugsId));
    Souvenir sakura = souvenirDao.insert(newSouvenir("Кружка «Сакура»", "240", 10, mugsId));
    souvenirDao.insert(newSouvenir("Футболка «Ужгород»", "450", 12, shirtsId));
    check(castle.getId() > 0, "INSERT: база призначила id=" + castle.getId());

    List<Souvenir> all = souvenirDao.findAll();
    printAll(all);
    check(all.size() == 5, "SELECT (всі): знайдено 5 сувенірів");
    check(souvenirDao.findById(castle.getId()).equals(castle),
        "SELECT (за id): отримано той самий сувенір");
    check(souvenirDao.findByCategoryId(mugsId).size() == 2,
        "SELECT (зв'язок 1:N): у категорії «Кружки» 2 сувеніри");
    check(souvenirDao.findByCategoryName("Магніти").size() == 2,
        "SELECT (JOIN): у категорії «Магніти» 2 сувеніри");

    souvenirDao.update(
        Souvenir.builder().name(sakura.getName()).price(new BigDecimal("199.99")).quantity(8)
            .addedOn(sakura.getAddedOn()).categoryId(sakura.getCategoryId())
            .id(sakura.getId()).build());
    Souvenir reloaded = souvenirDao.findById(sakura.getId());
    check(reloaded.getPrice().compareTo(new BigDecimal("199.99")) == 0
            && reloaded.getQuantity() == 8,
        "UPDATE: нова ціна та кількість збережені");

    souvenirDao.delete(castle.getId());
    check(souvenirDao.findAll().size() == 4, "DELETE: у таблиці залишилось 4 сувеніри");
    expectFailure(
        () -> souvenirDao.findById(castle.getId()),
        EntityNotFoundException.class,
        "SELECT (за id): видалений сувенір дає EntityNotFoundException");
  }

  private static void testConstraints(CategoryDao categoryDao, SouvenirDao souvenirDao) {
    printTitle("Обмеження та власні винятки");

    expectFailure(
        () -> souvenirDao.insert(newSouvenir("Сувенір без категорії", "10", 1, 9999)),
        ConstraintViolationException.class,
        "Неіснуюча категорія: ConstraintViolationException (FOREIGN KEY)");
    expectFailure(
        () -> categoryDao.insert(newCategory("Магніти", "Дубль назви")),
        DuplicateEntityException.class,
        "Повторна назва категорії: DuplicateEntityException (UNIQUE)");

    Category mugs = categoryDao.findByName("Кружки").orElseThrow();
    expectFailure(
        () -> categoryDao.delete(mugs.getId()),
        ConstraintViolationException.class,
        "Категорія з сувенірами: ConstraintViolationException (FOREIGN KEY)");

    for (Souvenir souvenir : souvenirDao.findByCategoryId(mugs.getId())) {
      souvenirDao.delete(souvenir.getId());
    }
    categoryDao.delete(mugs.getId());
    check(categoryDao.findByName("Кружки").isEmpty(),
        "Після видалення сувенірів категорію видалено");
  }

  private static void testPoolExhaustion() throws SQLException {
    printTitle("Вичерпання пулу");
    ConnectionPool small = new ConnectionPool(new H2ConnectionProvider(), 2, 300);
    try {
      Connection first = small.getConnection();
      Connection second = small.getConnection();
      check(small.getAvailableCount() == 0, "Обидва з'єднання малого пулу видано");
      expectFailure(
          small::getConnection,
          ConnectionPoolException.class,
          "Третє з'єднання не видано: ConnectionPoolException (час очікування вичерпано)");
      first.close();
      try (Connection third = small.getConnection()) {
        check(third.isValid(2), "Після повернення з'єднання пул видав його знову");
      }
      second.close();
    } finally {
      small.shutdown();
    }
  }

  private static Category newCategory(String name, String description) {
    return Category.builder().name(name).description(description).build();
  }

  private static Souvenir newSouvenir(String name, String price, int quantity, long categoryId) {
    return Souvenir.builder().name(name).price(new BigDecimal(price)).quantity(quantity)
        .addedOn(TEST_DATE).categoryId(categoryId).build();
  }

  private static boolean allFieldsFinal(Class<?> type) {
    for (Field field : type.getDeclaredFields()) {
      if (!Modifier.isStatic(field.getModifiers()) && !Modifier.isFinal(field.getModifiers())) {
        return false;
      }
    }
    return true;
  }

  private static void expectFailure(
      Runnable action, Class<? extends RuntimeException> expected, String message) {
    try {
      action.run();
    } catch (RuntimeException e) {
      if (expected.isInstance(e)) {
        check(true, message);
        return;
      }
      throw new AssertionError(
          "Очікувалась " + expected.getSimpleName() + ", отримано " + e + ": " + message, e);
    }
    throw new AssertionError(
        "Очікувалась " + expected.getSimpleName() + ", але винятку не було: " + message);
  }

  private static void check(boolean condition, String message) {
    if (!condition) {
      throw new AssertionError("ПРОВАЛЕНО: " + message);
    }
    System.out.println("  [OK] " + message);
  }

  private static void printTitle(String title) {
    System.out.println();
    System.out.println("--- " + title + " ---");
  }

  private static void printAll(List<?> items) {
    for (Object item : items) {
      System.out.println("  " + item);
    }
  }
}

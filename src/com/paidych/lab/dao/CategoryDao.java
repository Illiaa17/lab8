package com.paidych.lab.dao;

import com.paidych.lab.model.Category;
import java.util.Optional;

public interface CategoryDao extends CrudDao<Category> {

  Optional<Category> findByName(String name);
}

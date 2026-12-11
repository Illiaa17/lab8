package com.paidych.lab.dao;

import com.paidych.lab.model.Souvenir;
import java.util.List;

public interface SouvenirDao extends CrudDao<Souvenir> {

  List<Souvenir> findByCategoryId(long categoryId);

  List<Souvenir> findByCategoryName(String categoryName);
}

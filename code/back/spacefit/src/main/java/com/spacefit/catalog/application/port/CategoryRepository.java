package com.spacefit.catalog.application.port;

import com.spacefit.catalog.domain.category.Category;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository {

	Optional<Category> findById(UUID id);

	Optional<Category> findByIdForUpdate(UUID id);

	List<Category> findSiblings(UUID parentId);

	List<Category> findAll();

	boolean existsActiveChild(UUID categoryId);

	Category save(Category category);
}

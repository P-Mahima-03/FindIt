package com.findit.repo;

import com.findit.model.ItemCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ItemCategoryRepository extends JpaRepository<ItemCategory, Long> {
    Optional<ItemCategory> findByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCase(String name);
    List<ItemCategory> findByActiveTrueOrderByNameAsc();
    List<ItemCategory> findAllByOrderByNameAsc();
}

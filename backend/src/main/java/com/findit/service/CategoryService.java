package com.findit.service;

import com.findit.dto.RoleDtos.CategoryDto;
import com.findit.dto.RoleDtos.CategoryRequest;
import com.findit.exception.ApiException;
import com.findit.model.ItemCategory;
import com.findit.model.User;
import com.findit.repo.ItemCategoryRepository;
import com.findit.repo.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CategoryService {

    private final ItemCategoryRepository categories;
    private final ItemRepository items;
    private final ActivityService activity;

    public CategoryService(
            ItemCategoryRepository categories,
            ItemRepository items,
            ActivityService activity
    ) {
        this.categories = categories;
        this.items = items;
        this.activity = activity;
    }

    public List<CategoryDto> listAll() {
        Map<String, Long> countMap = new HashMap<>();
        for (Object[] row : items.countGroupedByCategory()) {
            if (row[0] != null) {
                countMap.put(String.valueOf(row[0]).toLowerCase(), ((Number) row[1]).longValue());
            }
        }
        return categories.findAllByOrderByNameAsc().stream()
                .map(c -> new CategoryDto(
                        c.getId(),
                        c.getName(),
                        c.getDescription(),
                        c.isActive(),
                        countMap.getOrDefault(c.getName().toLowerCase(), 0L),
                        c.getCreatedAt()
                ))
                .toList();
    }

    public List<String> listActiveNames() {
        return categories.findByActiveTrueOrderByNameAsc().stream()
                .map(ItemCategory::getName)
                .toList();
    }

    @Transactional
    public CategoryDto create(CategoryRequest req, User admin) {
        String name = req.name().trim();
        if (categories.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("Category \"" + name + "\" already exists.");
        }
        ItemCategory c = new ItemCategory();
        c.setName(name);
        c.setDescription(req.description() != null && !req.description().isBlank() ? req.description().trim() : null);
        c.setActive(true);
        c.setCreatedAt(LocalDateTime.now());
        ItemCategory saved = categories.save(c);

        activity.log(admin, "CATEGORY_CREATED", "CATEGORY", saved.getId(),
                admin.getFullName() + " created category \"" + saved.getName() + "\".");

        return new CategoryDto(saved.getId(), saved.getName(), saved.getDescription(), saved.isActive(), 0L, saved.getCreatedAt());
    }

    @Transactional
    public CategoryDto update(Long id, CategoryRequest req, User admin) {
        ItemCategory c = categories.findById(id)
                .orElseThrow(() -> ApiException.notFound("Category not found."));
        String name = req.name().trim();
        if (!c.getName().equalsIgnoreCase(name) && categories.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("Another category named \"" + name + "\" already exists.");
        }
        c.setName(name);
        c.setDescription(req.description() != null && !req.description().isBlank() ? req.description().trim() : null);
        ItemCategory saved = categories.save(c);

        activity.log(admin, "CATEGORY_UPDATED", "CATEGORY", saved.getId(),
                admin.getFullName() + " updated category \"" + saved.getName() + "\".");

        return new CategoryDto(saved.getId(), saved.getName(), saved.getDescription(), saved.isActive(), 0L, saved.getCreatedAt());
    }

    @Transactional
    public CategoryDto toggleStatus(Long id, boolean active, User admin) {
        ItemCategory c = categories.findById(id)
                .orElseThrow(() -> ApiException.notFound("Category not found."));
        c.setActive(active);
        ItemCategory saved = categories.save(c);

        activity.log(admin, active ? "CATEGORY_ENABLED" : "CATEGORY_DISABLED", "CATEGORY", saved.getId(),
                admin.getFullName() + (active ? " activated " : " deactivated ") + "category \"" + saved.getName() + "\".");

        return new CategoryDto(saved.getId(), saved.getName(), saved.getDescription(), saved.isActive(), 0L, saved.getCreatedAt());
    }
}

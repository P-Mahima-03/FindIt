package com.findit.service;

import com.findit.dto.RoleDtos.CategoryRequest;
import com.findit.model.ItemCategory;
import com.findit.model.User;
import com.findit.repo.ItemCategoryRepository;
import com.findit.repo.ItemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock ItemCategoryRepository categories;
    @Mock ItemRepository items;
    @Mock ActivityService activity;
    @InjectMocks CategoryService service;

    @Test
    void listActiveNamesReturnsNames() {
        ItemCategory c = new ItemCategory();
        c.setName("Books");
        when(categories.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(c));
        assertEquals(List.of("Books"), service.listActiveNames());
    }

    @Test
    void listAllMapsCategoryCountsIgnoringCase() {
        ItemCategory c = new ItemCategory();
        org.springframework.test.util.ReflectionTestUtils.setField(c, "id", 1L);
        c.setName("Books");
        c.setActive(true);
        when(items.countGroupedByCategory()).thenReturn(List.<Object[]>of(new Object[]{"books", 4L}));
        when(categories.findAllByOrderByNameAsc()).thenReturn(List.of(c));
        var result = service.listAll();
        assertEquals(4L, result.get(0).itemCount());
    }

    @Test
    void createTrimsNameAndDescription() {
        User admin = mock(User.class);
        when(admin.getFullName()).thenReturn("Admin");
        when(categories.existsByNameIgnoreCase("Books")).thenReturn(false);
        when(categories.save(any(ItemCategory.class))).thenAnswer(inv -> {
            ItemCategory c = inv.getArgument(0);
            org.springframework.test.util.ReflectionTestUtils.setField(c, "id", 10L);
            return c;
        });
        var result = service.create(new CategoryRequest(" Books ", " Reading materials "), admin);
        assertEquals("Books", result.name());
        assertEquals("Reading materials", result.description());
        verify(activity).log(eq(admin), eq("CATEGORY_CREATED"), eq("CATEGORY"), eq(10L), anyString());
    }

    @Test
    void createRejectsDuplicateName() {
        User admin = mock(User.class);
        when(categories.existsByNameIgnoreCase("Books")).thenReturn(true);
        assertThrows(RuntimeException.class,
                () -> service.create(new CategoryRequest(" Books ", null), admin));
        verify(categories, never()).save(any());
    }

    @Test
    void toggleStatusUpdatesCategory() {
        User admin = mock(User.class);
        when(admin.getFullName()).thenReturn("Admin");
        ItemCategory c = new ItemCategory();
        org.springframework.test.util.ReflectionTestUtils.setField(c, "id", 5L);
        c.setName("Books");
        c.setActive(true);
        when(categories.findById(5L)).thenReturn(Optional.of(c));
        when(categories.save(c)).thenReturn(c);
        var result = service.toggleStatus(5L, false, admin);
        assertFalse(result.active());
        verify(activity).log(eq(admin), eq("CATEGORY_DISABLED"), eq("CATEGORY"), eq(5L), anyString());
    }
}

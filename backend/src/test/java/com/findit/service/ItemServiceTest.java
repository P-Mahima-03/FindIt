package com.findit.service;

import com.findit.dto.ItemDtos.ItemRequest;
import com.findit.exception.ApiException;
import com.findit.model.*;
import com.findit.repo.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ItemServiceTest {

    @Mock ItemRepository items;
    @Mock ClaimRepository claims;
    @Mock ItemCategoryRepository categoryRepo;
    @Mock UserRepository users;
    @Mock FileStorageService fileStorage;
    @Mock ActivityService activity;
    @Mock NotificationService notifications;

    @InjectMocks ItemService service;

    @Test
    void listCategoriesUsesDefaultWhenDatabaseIsEmpty() {
        when(categoryRepo.findByActiveTrueOrderByNameAsc()).thenReturn(List.of());
        when(items.findDistinctCategories()).thenReturn(List.of("Custom"));

        var result = service.listCategories();

        assertTrue(result.contains("Electronics"));
        assertTrue(result.contains("Custom"));
    }

    @Test
    void listCategoriesUsesActiveDatabaseCategories() {
        ItemCategory category = new ItemCategory();
        category.setName("Books");

        when(categoryRepo.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(category));
        when(items.findDistinctCategories()).thenReturn(List.of("Books", "Keys"));

        var result = service.listCategories();

        assertEquals(List.of("Books", "Keys"), result);
    }

    @Test
    void findItemReturnsExistingItem() {
        Item item = new Item();
        when(items.findById(1L)).thenReturn(Optional.of(item));

        assertSame(item, service.findItem(1L));
    }

    @Test
    void findItemThrowsWhenMissing() {
        when(items.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> service.findItem(99L));
    }

    @Test
    void isOwnerMatchesReporterEmailIgnoringCase() {
        Item item = new Item();
        item.setReporterEmail("student@example.com");

        User user = new User();
        user.setEmail("STUDENT@example.com");

        assertTrue(service.isOwner(item, user));
    }

    @Test
    void createTrimsFieldsAndSetsDefaultStatus() {
        User user = new User();
        user.setFullName("Student");
        user.setEmail("student@example.com");
        user.setRole(Role.STUDENT);

        ItemRequest request = new ItemRequest(
                " Lost Phone ",
                " Black phone near the library ",
                ItemType.LOST,
                " Electronics ",
                " Main Library ",
                LocalDate.now(),
                null
        );

        when(items.save(any(Item.class))).thenAnswer(invocation -> {
            Item saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 10L);
            return saved;
        });

        var result = service.create(request, user);

        assertEquals("Lost Phone", result.title());
        assertEquals("Electronics", result.category());
        assertEquals("Main Library", result.location());
        assertEquals(ItemStatus.OPEN, result.status());
        assertFalse(result.flagged());
        verify(activity).log(eq(user), eq("ITEM_CREATED"), eq("ITEM"), eq(10L), anyString());
    }

    @Test
    void deleteRejectsAnotherStudentsItem() {
        User owner = new User();
        owner.setEmail("owner@example.com");
        ReflectionTestUtils.setField(owner, "id", 1L);
        owner.setRole(Role.STUDENT);

        User other = new User();
        other.setEmail("other@example.com");
        ReflectionTestUtils.setField(other, "id", 2L);
        other.setRole(Role.STUDENT);

        Item item = new Item();
        item.setReporter(owner);
        item.setReporterEmail("owner@example.com");
        item.setTitle("Lost Phone");

        when(items.findById(5L)).thenReturn(Optional.of(item));

        assertThrows(ApiException.class, () -> service.delete(5L, other));

        verify(items, never()).delete(any(Item.class));
    }
}

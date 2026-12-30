package com.findit.web;

import com.findit.dto.ItemDtos.*;
import com.findit.model.ItemStatus;
import com.findit.model.ItemType;
import com.findit.model.User;
import com.findit.security.CurrentUser;
import com.findit.service.ItemService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ItemControllerTest {

    @Mock
    private ItemService itemService;

    @Mock
    private CurrentUser currentUser;

    @Mock
    private User user;

    @InjectMocks
    private ItemController itemController;

    @Test
    void listPassesAllFiltersAndPaginationToService() {
        LocalDate from = LocalDate.now().minusDays(5);
        LocalDate to = LocalDate.now();
        PageResponse<ItemDto> expected = new PageResponse<>(List.of(), 0, 9, 0, 0, true, true);

        when(itemService.list(ItemType.LOST, "Electronics", ItemStatus.OPEN, true,
                "Library", from, to, "phone", 0, 9, "createdAt", "desc"))
                .thenReturn(expected);

        assertSame(expected, itemController.list(ItemType.LOST, "Electronics",
                ItemStatus.OPEN, true, "Library", from, to, "phone",
                0, 9, "createdAt", "desc"));

        verify(itemService).list(ItemType.LOST, "Electronics", ItemStatus.OPEN, true,
                "Library", from, to, "phone", 0, 9, "createdAt", "desc");
        verifyNoInteractions(currentUser);
    }

    @Test
    void categoriesReturnsServiceResult() {
        List<String> expected = List.of("Electronics", "Books");
        when(itemService.listCategories()).thenReturn(expected);

        assertSame(expected, itemController.categories());

        verify(itemService).listCategories();
    }

    @Test
    void myItemsUsesCurrentUser() {
        List<ItemDto> expected = List.of(mock(ItemDto.class));
        when(currentUser.require()).thenReturn(user);
        when(itemService.listMyItems(user)).thenReturn(expected);

        assertSame(expected, itemController.myItems());

        verify(itemService).listMyItems(user);
    }

    @Test
    void getReturnsItemById() {
        ItemDto expected = mock(ItemDto.class);
        when(itemService.getById(12L)).thenReturn(expected);

        assertSame(expected, itemController.get(12L));

        verify(itemService).getById(12L);
        verifyNoInteractions(currentUser);
    }

    @Test
    void createUsesCurrentUserAndReturnsCreatedItem() {
        ItemRequest request = new ItemRequest("Lost phone", "Black phone lost near library",
                ItemType.LOST, "Electronics", "Library", LocalDate.now(), ItemStatus.OPEN);
        ItemDto expected = mock(ItemDto.class);
        when(currentUser.require()).thenReturn(user);
        when(itemService.create(request, user)).thenReturn(expected);

        assertSame(expected, itemController.create(request));

        verify(itemService).create(request, user);
    }

    @Test
    void updatePassesIdRequestAndCurrentUser() {
        ItemRequest request = new ItemRequest("Found phone", "Black phone found near library",
                ItemType.FOUND, "Electronics", "Library", LocalDate.now(), ItemStatus.OPEN);
        ItemDto expected = mock(ItemDto.class);
        when(currentUser.require()).thenReturn(user);
        when(itemService.update(12L, request, user)).thenReturn(expected);

        assertSame(expected, itemController.update(12L, request));

        verify(itemService).update(12L, request, user);
    }

    @Test
    void deletePassesIdAndCurrentUser() {
        when(currentUser.require()).thenReturn(user);

        assertDoesNotThrow(() -> itemController.delete(12L));

        verify(itemService).delete(12L, user);
    }

    @Test
    void uploadImagePassesFileAndCurrentUser() {
        MultipartFile file = mock(MultipartFile.class);
        ItemDto expected = mock(ItemDto.class);
        when(currentUser.require()).thenReturn(user);
        when(itemService.uploadImage(12L, file, user)).thenReturn(expected);

        assertSame(expected, itemController.uploadImage(12L, file));

        verify(itemService).uploadImage(12L, file, user);
    }

    @Test
    void flagPassesRequestAndCurrentUser() {
        FlagItemRequest request = new FlagItemRequest("Suspicious listing");
        ItemDto expected = mock(ItemDto.class);
        when(currentUser.require()).thenReturn(user);
        when(itemService.flag(12L, request, user)).thenReturn(expected);

        assertSame(expected, itemController.flag(12L, request));

        verify(itemService).flag(12L, request, user);
    }
}

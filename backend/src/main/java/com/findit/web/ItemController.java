package com.findit.web;

import com.findit.dto.ItemDtos.*;
import com.findit.model.ItemStatus;
import com.findit.model.ItemType;
import com.findit.security.CurrentUser;
import com.findit.service.ItemService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService itemService;
    private final CurrentUser currentUser;

    public ItemController(ItemService itemService, CurrentUser currentUser) {
        this.itemService = itemService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public PageResponse<ItemDto> list(
            @RequestParam(required = false) ItemType type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) ItemStatus status,
            @RequestParam(required = false) Boolean flagged,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "9") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return itemService.list(type, category, status, flagged, location, dateFrom, dateTo, q, page, size, sortBy, sortDir);
    }

    @GetMapping("/categories")
    public List<String> categories() {
        return itemService.listCategories();
    }

    @GetMapping("/my")
    public List<ItemDto> myItems() {
        return itemService.listMyItems(currentUser.require());
    }

    @GetMapping("/{id}")
    public ItemDto get(@PathVariable Long id) {
        return itemService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ItemDto create(@Valid @RequestBody ItemRequest request) {
        return itemService.create(request, currentUser.require());
    }

    @PutMapping("/{id}")
    public ItemDto update(@PathVariable Long id, @Valid @RequestBody ItemRequest request) {
        return itemService.update(id, request, currentUser.require());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        itemService.delete(id, currentUser.require());
    }

    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ItemDto uploadImage(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return itemService.uploadImage(id, file, currentUser.require());
    }

    @PostMapping("/{id}/flag")
    public ItemDto flag(@PathVariable Long id, @Valid @RequestBody FlagItemRequest request) {
        return itemService.flag(id, request, currentUser.require());
    }
}

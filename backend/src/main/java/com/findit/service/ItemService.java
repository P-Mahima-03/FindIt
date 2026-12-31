package com.findit.service;

import com.findit.dto.ItemDtos.*;
import com.findit.exception.ApiException;
import com.findit.model.*;
import com.findit.repo.ClaimRepository;
import com.findit.repo.ItemCategoryRepository;
import com.findit.repo.ItemRepository;
import com.findit.repo.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ItemService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("createdAt", "eventDate", "title", "category", "status");
    private static final List<String> DEFAULT_CATEGORIES = List.of(
            "Electronics", "Accessories", "Documents", "Keys", "Bags & Wallets", "Clothing", "Books & Stationery", "Other"
    );

    private final ItemRepository items;
    private final ClaimRepository claims;
    private final ItemCategoryRepository categoryRepo;
    private final UserRepository users;
    private final FileStorageService fileStorage;
    private final ActivityService activity;
    private final NotificationService notifications;

    public ItemService(
            ItemRepository items,
            ClaimRepository claims,
            ItemCategoryRepository categoryRepo,
            UserRepository users,
            FileStorageService fileStorage,
            ActivityService activity,
            NotificationService notifications
    ) {
        this.items = items;
        this.claims = claims;
        this.categoryRepo = categoryRepo;
        this.users = users;
        this.fileStorage = fileStorage;
        this.activity = activity;
        this.notifications = notifications;
    }

    public PageResponse<ItemDto> list(
            ItemType type,
            String category,
            ItemStatus status,
            Boolean flagged,
            String location,
            LocalDate dateFrom,
            LocalDate dateTo,
            String q,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        if(dateFrom!=null && dateTo!=null && dateFrom.isAfter(dateTo))throw ApiException.badRequest("Start date cannot be after end date.");
        Specification<Item> spec = (root, query, cb) -> cb.conjunction();

        if (type != null) {
            spec = spec.and((r, qy, cb) -> cb.equal(r.get("type"), type));
        }
        if (category != null && !category.isBlank()) {
            String catLower = category.trim().toLowerCase(Locale.ROOT);
            spec = spec.and((r, qy, cb) -> cb.equal(cb.lower(r.get("category")), catLower));
        }
        if (status != null) {
            spec = spec.and((r, qy, cb) -> cb.equal(r.get("status"), status));
        }
        if (flagged != null) {
            spec = spec.and((r, qy, cb) -> cb.equal(r.get("flagged"), flagged));
        }
        if (location != null && !location.isBlank()) {
            String locPattern = containsPattern(location);
            spec = spec.and((r, qy, cb) -> cb.like(cb.lower(r.get("location")), locPattern, '!'));
        }
        if (dateFrom != null) {
            spec = spec.and((r, qy, cb) -> cb.greaterThanOrEqualTo(r.get("eventDate"), dateFrom));
        }
        if (dateTo != null) {
            spec = spec.and((r, qy, cb) -> cb.lessThanOrEqualTo(r.get("eventDate"), dateTo));
        }
        if (q != null && !q.isBlank()) {
            String pattern = containsPattern(q);
            spec = spec.and((r, qy, cb) -> cb.or(
                    cb.like(cb.lower(r.get("title")), pattern, '!'),
                    cb.like(cb.lower(r.get("description")), pattern, '!'),
                    cb.like(cb.lower(r.get("location")), pattern, '!'),
                    cb.like(cb.lower(r.get("category")), pattern, '!')
            ));
        }

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        String safeSort = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(direction, safeSort).and(Sort.by(direction, "id")));

        Page<Item> result = items.findAll(spec, pageable);
        List<ItemDto> dtos = toDtos(result.getContent());

        return new PageResponse<>(
                dtos,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isFirst(),
                result.isLast()
        );
    }

    static String containsPattern(String value) {
        return "%" + value.trim().toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    public List<ItemDto> listMyItems(User user) {
        return toDtos(items.findByReporterEmailIgnoreCaseOrderByCreatedAtDesc(user.getEmail()));
    }

    public List<String> listCategories() {
        LinkedHashSet<String> merged = new LinkedHashSet<>();
        List<String> activeDb = categoryRepo.findByActiveTrueOrderByNameAsc().stream()
                .map(ItemCategory::getName)
                .toList();
        if (!activeDb.isEmpty()) {
            merged.addAll(activeDb);
        } else {
            merged.addAll(DEFAULT_CATEGORIES);
        }
        merged.addAll(items.findDistinctCategories());
        return List.copyOf(merged);
    }

    public ItemDto getById(Long id) {
        return toDto(findItem(id));
    }

    @Transactional
    public ItemDto create(ItemRequest req, User user) {
        Item item = new Item();
        applyFields(item, req);
        item.setReporter(user);
        item.setReporterName(user.getFullName());
        item.setReporterEmail(user.getEmail());
        item.setStatus(ItemStatus.OPEN);
        item.setFlagged(false);
        item.setModerationStatus(ModerationStatus.NONE);
        item.setCreatedAt(LocalDateTime.now());
        item.setUpdatedAt(LocalDateTime.now());
        Item saved = items.save(item);

        activity.log(user, "ITEM_CREATED", "ITEM", saved.getId(),
                user.getFullName() + " posted a " + saved.getType() + " report: " + saved.getTitle());

        if (saved.getType() == ItemType.FOUND) {
            for (User staffMember : users.findByRole(Role.STAFF)) {
                notifications.notifyUser(staffMember,
                        "New Found Item Reported",
                        user.getFullName() + " reported a found item: \"" + saved.getTitle() + "\" at " + saved.getLocation() + ".",
                        "INFO", "ITEM", saved.getId());
            }
        }

        return toDto(saved);
    }

    @Transactional
    public ItemDto update(Long id, ItemRequest req, User user) {
        Item item = findItem(id);
        ensureOwnerOrAdminOrStaff(item, user);

        applyFields(item, req);
        if (req.status() != null && (user.getRole() == Role.ADMIN || user.getRole() == Role.STAFF
                || req.status() == ItemStatus.OPEN || req.status() == ItemStatus.CLOSED)) {
            item.setStatus(req.status());
        }
        item.setUpdatedAt(LocalDateTime.now());
        Item saved = items.save(item);

        activity.log(user, "ITEM_UPDATED", "ITEM", saved.getId(),
                user.getFullName() + " updated report: " + saved.getTitle());

        return toDto(saved);
    }

    @Transactional
    public void delete(Long id, User user) {
        Item item = findItem(id);
        if (user.getRole() != Role.ADMIN && !isOwner(item, user)) {
            throw ApiException.forbidden("You can only delete your own reports.");
        }

        String title = item.getTitle();
        String imageUrl = item.getImageUrl();

        claims.deleteByItemId(item.getId());
        items.delete(item);
        fileStorage.deleteQuietly(imageUrl);

        activity.log(user, "ITEM_DELETED", "ITEM", id,
                user.getFullName() + " deleted report: " + title);
    }

    @Transactional
    public ItemDto uploadImage(Long id, MultipartFile file, User user) {
        Item item = findItem(id);
        ensureOwnerOrAdminOrStaff(item, user);

        String filename = fileStorage.storeImage(file);
        String oldUrl = item.getImageUrl();
        item.setImageUrl("/api/files/" + filename);
        item.setUpdatedAt(LocalDateTime.now());
        Item saved = items.save(item);

        fileStorage.deleteQuietly(oldUrl);

        activity.log(user, "IMAGE_UPLOADED", "ITEM", saved.getId(),
                user.getFullName() + " uploaded an image for: " + saved.getTitle());

        return toDto(saved);
    }

    @Transactional
    public ItemDto flag(Long id, FlagItemRequest req, User user) {
        Item item = findItem(id);
        if (isOwner(item, user)) {
            throw ApiException.badRequest("You cannot flag your own listing.");
        }
        item.setFlagged(true);
        item.setFlagReason(req.reason().trim());
        item.setFlaggedBy(user);
        item.setFlaggedAt(LocalDateTime.now());
        item.setModerationStatus(ModerationStatus.FLAGGED);
        item.setUpdatedAt(LocalDateTime.now());
        Item saved = items.save(item);

        activity.log(user, "ITEM_FLAGGED", "ITEM", saved.getId(),
                user.getFullName() + " flagged \"" + saved.getTitle() + "\" for review.");

        for (User mod : users.findByRole(Role.MODERATOR)) {
            notifications.notifyUser(mod,
                    "Item Flagged for Review",
                    user.getFullName() + " flagged \"" + saved.getTitle() + "\": " + req.reason().trim(),
                    "MODERATION", "ITEM", saved.getId());
        }

        return toDto(saved);
    }

    @Transactional
    public ItemDto unflag(Long id, User adminOrMod) {
        Item item = findItem(id);
        item.setFlagged(false);
        item.setFlagReason(null);
        item.setModerationStatus(ModerationStatus.APPROVED);
        item.setModeratedBy(adminOrMod);
        item.setModeratedAt(LocalDateTime.now());
        item.setUpdatedAt(LocalDateTime.now());
        Item saved = items.save(item);

        activity.log(adminOrMod, "ITEM_UNFLAGGED", "ITEM", saved.getId(),
                adminOrMod.getFullName() + " cleared the flag on \"" + saved.getTitle() + "\".");

        return toDto(saved);
    }

    public Item findItem(Long id) {
        return items.findById(id).orElseThrow(() -> ApiException.notFound("Report not found."));
    }

    public ItemDto toDto(Item item) {
        long pending = claims.countByItemIdAndStatus(item.getId(), ClaimStatus.PENDING);
        long total = claims.countByItemId(item.getId());
        return ItemDto.from(item, pending, total);
    }

    private List<ItemDto> toDtos(List<Item> itemList) {
        if (itemList.isEmpty()) {
            return List.of();
        }
        List<Long> itemIds = itemList.stream()
                .map(Item::getId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, long[]> countsByItem = new HashMap<>();
        if (!itemIds.isEmpty()) {
            for (Object[] row : claims.countClaimsByItemIds(itemIds, ClaimStatus.PENDING)) {
                long itemId = ((Number) row[0]).longValue();
                long total = row[1] != null ? ((Number) row[1]).longValue() : 0L;
                long pending = row[2] != null ? ((Number) row[2]).longValue() : 0L;
                countsByItem.put(itemId, new long[]{pending, total});
            }
        }
        return itemList.stream()
                .map(item -> {
                    long[] counts = countsByItem.getOrDefault(item.getId(), new long[]{0L, 0L});
                    return ItemDto.from(item, counts[0], counts[1]);
                })
                .toList();
    }

    public boolean isOwner(Item item, User user) {
        if (item.getReporter() != null && item.getReporter().getId().equals(user.getId())) {
            return true;
        }
        return item.getReporterEmail() != null && item.getReporterEmail().equalsIgnoreCase(user.getEmail());
    }

    private void ensureOwnerOrAdminOrStaff(Item item, User user) {
        if (user.getRole() == Role.ADMIN || user.getRole() == Role.STAFF || isOwner(item, user)) {
            return;
        }
        throw ApiException.forbidden("You can only modify your own reports.");
    }

    private void applyFields(Item item, ItemRequest req) {
        item.setTitle(req.title().trim());
        item.setDescription(req.description().trim());
        item.setType(req.type());
        item.setCategory(req.category().trim());
        item.setLocation(req.location().trim());
        item.setEventDate(req.eventDate());
    }
}

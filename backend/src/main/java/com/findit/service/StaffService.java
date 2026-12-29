package com.findit.service;

import com.findit.dto.ClaimDtos.ClaimDto;
import com.findit.dto.ClaimDtos.ClaimReviewRequest;
import com.findit.dto.DashboardDtos.ActivityLogDto;
import com.findit.dto.ItemDtos.ItemDto;
import com.findit.dto.RoleDtos.*;
import com.findit.exception.ApiException;
import com.findit.model.*;
import com.findit.repo.ActivityLogRepository;
import com.findit.repo.ClaimRepository;
import com.findit.repo.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class StaffService {

    private static final List<String> STAFF_ACTIONS = List.of(
            "ITEM_VERIFIED", "ITEM_STATUS_UPDATED", "ITEM_HANDED_OVER",
            "CLAIM_APPROVED", "CLAIM_REJECTED", "CLAIM_HANDED_OVER"
    );

    private static final Map<ItemStatus, Set<ItemStatus>> ALLOWED_TRANSITIONS = Map.of(
            ItemStatus.OPEN, EnumSet.of(ItemStatus.VERIFIED, ItemStatus.CLAIM_PENDING, ItemStatus.READY_FOR_HANDOVER, ItemStatus.CLOSED),
            ItemStatus.VERIFIED, EnumSet.of(ItemStatus.OPEN, ItemStatus.CLAIM_PENDING, ItemStatus.READY_FOR_HANDOVER, ItemStatus.CLAIMED, ItemStatus.HANDED_OVER, ItemStatus.CLOSED),
            ItemStatus.CLAIM_PENDING, EnumSet.of(ItemStatus.OPEN, ItemStatus.VERIFIED, ItemStatus.CLAIMED, ItemStatus.READY_FOR_HANDOVER, ItemStatus.CLOSED),
            ItemStatus.CLAIMED, EnumSet.of(ItemStatus.READY_FOR_HANDOVER, ItemStatus.HANDED_OVER, ItemStatus.CLOSED),
            ItemStatus.READY_FOR_HANDOVER, EnumSet.of(ItemStatus.HANDED_OVER, ItemStatus.CLAIMED, ItemStatus.CLOSED),
            ItemStatus.HANDED_OVER, EnumSet.of(ItemStatus.CLOSED),
            ItemStatus.CLOSED, EnumSet.of(ItemStatus.OPEN),
            ItemStatus.RESTRICTED, EnumSet.noneOf(ItemStatus.class)
    );

    private final ItemRepository items;
    private final ClaimRepository claims;
    private final ActivityLogRepository activityLogs;
    private final ItemService itemService;
    private final ActivityService activity;
    private final NotificationService notifications;

    public StaffService(
            ItemRepository items,
            ClaimRepository claims,
            ActivityLogRepository activityLogs,
            ItemService itemService,
            ActivityService activity,
            NotificationService notifications
    ) {
        this.items = items;
        this.claims = claims;
        this.activityLogs = activityLogs;
        this.itemService = itemService;
        this.activity = activity;
        this.notifications = notifications;
    }

    public StaffStatsDto getStats() {
        List<Item> allItems = items.findAll();
        long pendingVerification = allItems.stream()
                .filter(i -> !i.isStaffVerified() && i.getStatus() != ItemStatus.HANDED_OVER && i.getStatus() != ItemStatus.CLOSED && i.getStatus() != ItemStatus.RESTRICTED)
                .count();
        long newlyReportedFound = allItems.stream()
                .filter(i -> i.getType() == ItemType.FOUND && !i.isStaffVerified() && i.getStatus() == ItemStatus.OPEN)
                .count();
        long verifiedItems = items.countByStaffVerifiedTrue();
        long pendingHandovers = allItems.stream()
                .filter(i -> i.getStatus() == ItemStatus.CLAIMED || i.getStatus() == ItemStatus.READY_FOR_HANDOVER)
                .count();
        long completedHandovers = items.countByStatus(ItemStatus.HANDED_OVER);
        long pendingClaims = claims.countByStatus(ClaimStatus.PENDING);
        long approvedAwaitingHandover = claims.countByStatus(ClaimStatus.APPROVED);
        long totalHandled = verifiedItems + completedHandovers;

        return new StaffStatsDto(
                pendingVerification,
                newlyReportedFound,
                verifiedItems,
                pendingHandovers,
                completedHandovers,
                pendingClaims,
                approvedAwaitingHandover,
                totalHandled
        );
    }

    public List<ItemDto> listItems(String filter) {
        List<Item> all = items.findAllByOrderByCreatedAtDesc();
        return all.stream()
                .filter(i -> {
                    if (filter == null || filter.isBlank() || "all".equalsIgnoreCase(filter)) return true;
                    return switch (filter.toLowerCase()) {
                        case "pending_verification" -> !i.isStaffVerified()
                                && i.getStatus() != ItemStatus.HANDED_OVER
                                && i.getStatus() != ItemStatus.CLOSED
                                && i.getStatus() != ItemStatus.RESTRICTED;
                        case "newly_found" -> i.getType() == ItemType.FOUND && !i.isStaffVerified();
                        case "verified" -> i.isStaffVerified();
                        case "pending_handover" -> i.getStatus() == ItemStatus.CLAIMED || i.getStatus() == ItemStatus.READY_FOR_HANDOVER;
                        case "handed_over" -> i.getStatus() == ItemStatus.HANDED_OVER;
                        default -> true;
                    };
                })
                .map(itemService::toDto)
                .toList();
    }

    @Transactional
    public ItemDto verifyItem(Long itemId, StaffVerifyRequest req, User staff) {
        Item item = itemService.findItem(itemId);
        if (item.getStatus() == ItemStatus.RESTRICTED) {
            throw ApiException.conflict("Restricted items cannot be verified by staff.");
        }
        item.setStaffVerified(true);
        item.setVerifiedBy(staff);
        item.setVerifiedAt(LocalDateTime.now());
        item.setAssignedStaff(staff);
        if (req != null && req.staffNotes() != null && !req.staffNotes().isBlank()) {
            item.setStaffNotes(req.staffNotes().trim());
        }
        if (item.getStatus() == ItemStatus.OPEN) {
            item.setStatus(ItemStatus.VERIFIED);
        }
        item.setUpdatedAt(LocalDateTime.now());
        Item saved = items.save(item);

        activity.log(staff, "ITEM_VERIFIED", "ITEM", saved.getId(),
                staff.getFullName() + " verified item \"" + saved.getTitle() + "\".");

        notifications.notifyUser(saved.getReporter(),
                "Item Verified by Helpdesk",
                "Your report \"" + saved.getTitle() + "\" has been verified by campus staff.",
                "INFO", "ITEM", saved.getId());

        return itemService.toDto(saved);
    }

    @Transactional
    public ItemDto updateItemStatus(Long itemId, StaffStatusRequest req, User staff) {
        Item item = itemService.findItem(itemId);
        ItemStatus next = req.status();
        if (next == ItemStatus.RESTRICTED) {
            throw ApiException.forbidden("Only moderators or admins can restrict an item.");
        }
        if (item.getStatus() == ItemStatus.RESTRICTED) {
            throw ApiException.conflict("Restricted items cannot be transitioned by staff.");
        }
        if (item.getStatus() != next) {
            Set<ItemStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(item.getStatus(), Set.of());
            if (!allowed.contains(next)) {
                throw ApiException.badRequest("Invalid status transition from " + item.getStatus() + " to " + next + ".");
            }
        }
        item.setStatus(next);
        item.setAssignedStaff(staff);
        if (req.staffNotes() != null && !req.staffNotes().isBlank()) {
            item.setStaffNotes(req.staffNotes().trim());
        }
        item.setUpdatedAt(LocalDateTime.now());
        Item saved = items.save(item);

        activity.log(staff, "ITEM_STATUS_UPDATED", "ITEM", saved.getId(),
                staff.getFullName() + " updated \"" + saved.getTitle() + "\" status to " + next.name() + ".");

        return itemService.toDto(saved);
    }

    @Transactional
    public ItemDto completeItemHandover(Long itemId, StaffHandoverRequest req, User staff) {
        Item item = itemService.findItem(itemId);
        if (item.getStatus() == ItemStatus.RESTRICTED) {
            throw ApiException.conflict("Restricted items cannot be handed over.");
        }
        if (item.getStatus() == ItemStatus.HANDED_OVER) {
            throw ApiException.conflict("This item has already been handed over.");
        }

        item.setStatus(ItemStatus.HANDED_OVER);
        item.setStaffVerified(true);
        if (item.getVerifiedBy() == null) {
            item.setVerifiedBy(staff);
            item.setVerifiedAt(LocalDateTime.now());
        }
        item.setHandoverToName(req.recipientName().trim());
        item.setHandoverToEmail(req.recipientEmail() != null && !req.recipientEmail().isBlank() ? req.recipientEmail().trim() : null);
        item.setHandoverStudentId(req.studentIdNumber().trim());
        item.setHandoverNote(req.handoverNote() != null && !req.handoverNote().isBlank() ? req.handoverNote().trim() : null);
        item.setHandoverBy(staff);
        item.setHandoverAt(LocalDateTime.now());
        item.setAssignedStaff(staff);
        item.setUpdatedAt(LocalDateTime.now());
        Item saved = items.save(item);

        activity.log(staff, "ITEM_HANDED_OVER", "ITEM", saved.getId(),
                staff.getFullName() + " handed over \"" + saved.getTitle() + "\" to "
                        + saved.getHandoverToName() + " (ID: " + saved.getHandoverStudentId() + ").");

        notifications.notifyUser(saved.getReporter(),
                "Item Handover Completed",
                "\"" + saved.getTitle() + "\" has been officially handed over to " + saved.getHandoverToName() + ".",
                "HANDOVER", "ITEM", saved.getId());

        return itemService.toDto(saved);
    }

    public List<ClaimDto> listClaims() {
        return claims.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(ClaimDto::from)
                .toList();
    }

    @Transactional
    public ClaimDto reviewClaim(Long claimId, ClaimReviewRequest req, User staff) {
        Claim claim = claims.findById(claimId)
                .orElseThrow(() -> ApiException.notFound("Claim not found."));
        Item item = claim.getItem();

        if (req.status() != ClaimStatus.APPROVED && req.status() != ClaimStatus.REJECTED) {
            throw ApiException.badRequest("Staff review decision must be APPROVED or REJECTED.");
        }
        if (claim.getStatus() != ClaimStatus.PENDING) {
            throw ApiException.conflict("Only pending claims can be reviewed.");
        }

        claim.setStatus(req.status());
        claim.setReviewNote(req.reviewNote() != null && !req.reviewNote().isBlank() ? req.reviewNote().trim() : null);
        claim.setReviewedBy(staff);
        claim.setReviewedAt(LocalDateTime.now());
        Claim saved = claims.save(claim);

        if (req.status() == ClaimStatus.APPROVED) {
            item.setStatus(ItemStatus.READY_FOR_HANDOVER);
            item.setAssignedStaff(staff);
            List<Claim> others = claims.findByItemIdOrderByCreatedAtDesc(item.getId());
            for (Claim other : others) {
                if (!other.getId().equals(claim.getId()) && other.getStatus() == ClaimStatus.PENDING) {
                    other.setStatus(ClaimStatus.REJECTED);
                    other.setReviewNote("Another claim for this item was approved by helpdesk staff.");
                    other.setReviewedBy(staff);
                    other.setReviewedAt(LocalDateTime.now());
                    claims.save(other);
                }
            }
            notifications.notifyUser(claim.getClaimant(),
                    "Claim Approved — Ready for Pickup",
                    "Your claim for \"" + item.getTitle() + "\" was approved! Bring your student ID to the helpdesk.",
                    "CLAIM", "CLAIM", saved.getId());
        } else {
            long remainingPending = claims.countByItemIdAndStatus(item.getId(), ClaimStatus.PENDING);
            if (remainingPending == 0 && item.getStatus() == ItemStatus.CLAIM_PENDING) {
                item.setStatus(item.isStaffVerified() ? ItemStatus.VERIFIED : ItemStatus.OPEN);
            }
            notifications.notifyUser(claim.getClaimant(),
                    "Claim Rejected",
                    "Your claim for \"" + item.getTitle() + "\" was rejected by helpdesk staff.",
                    "CLAIM", "CLAIM", saved.getId());
        }
        item.setUpdatedAt(LocalDateTime.now());
        items.save(item);

        activity.log(staff, "CLAIM_" + req.status().name(), "CLAIM", saved.getId(),
                staff.getFullName() + " " + req.status().name().toLowerCase()
                        + " claim #" + saved.getId() + " for \"" + item.getTitle() + "\".");

        return ClaimDto.from(saved);
    }

    @Transactional
    public ClaimDto handoverClaim(Long claimId, StaffHandoverRequest req, User staff) {
        Claim claim = claims.findById(claimId)
                .orElseThrow(() -> ApiException.notFound("Claim not found."));
        Item item = claim.getItem();

        if (claim.getStatus() != ClaimStatus.APPROVED) {
            throw ApiException.badRequest("Only approved claims can proceed to handover.");
        }

        LocalDateTime now = LocalDateTime.now();
        claim.setStatus(ClaimStatus.HANDED_OVER);
        claim.setHandoverVerified(true);
        claim.setHandoverStudentId(req.studentIdNumber().trim());
        claim.setHandoverNote(req.handoverNote() != null && !req.handoverNote().isBlank() ? req.handoverNote().trim() : null);
        claim.setHandoverBy(staff);
        claim.setHandoverAt(now);
        Claim savedClaim = claims.save(claim);

        item.setStatus(ItemStatus.HANDED_OVER);
        item.setHandoverToName(req.recipientName().trim());
        item.setHandoverToEmail(req.recipientEmail() != null && !req.recipientEmail().isBlank()
                ? req.recipientEmail().trim() : claim.getClaimantEmail());
        item.setHandoverStudentId(req.studentIdNumber().trim());
        item.setHandoverNote(req.handoverNote() != null && !req.handoverNote().isBlank() ? req.handoverNote().trim() : null);
        item.setHandoverBy(staff);
        item.setHandoverAt(now);
        item.setAssignedStaff(staff);
        item.setUpdatedAt(now);
        items.save(item);

        activity.log(staff, "CLAIM_HANDED_OVER", "CLAIM", savedClaim.getId(),
                staff.getFullName() + " verified ID " + savedClaim.getHandoverStudentId()
                        + " and handed over \"" + item.getTitle() + "\" to " + req.recipientName().trim() + ".");

        notifications.notifyUser(claim.getClaimant(),
                "Handover Complete",
                "You have collected \"" + item.getTitle() + "\". Verified by " + staff.getFullName() + ".",
                "HANDOVER", "ITEM", item.getId());

        return ClaimDto.from(savedClaim);
    }

    public List<ClaimDto> listHandovers() {
        return claims.findByStatusInOrderByCreatedAtDesc(List.of(ClaimStatus.APPROVED, ClaimStatus.HANDED_OVER))
                .stream()
                .map(ClaimDto::from)
                .toList();
    }

    public List<ActivityLogDto> getActivityHistory() {
        return activityLogs.findTop50ByActionInOrderByCreatedAtDesc(STAFF_ACTIONS)
                .stream()
                .map(ActivityLogDto::from)
                .toList();
    }
}

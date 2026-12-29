package com.findit.service;

import com.findit.dto.ClaimDtos.ClaimDto;
import com.findit.dto.DashboardDtos.ActivityLogDto;
import com.findit.dto.ItemDtos.ItemDto;
import com.findit.dto.RoleDtos.*;
import com.findit.exception.ApiException;
import com.findit.model.*;
import com.findit.repo.ActivityLogRepository;
import com.findit.repo.ClaimRepository;
import com.findit.repo.ItemRepository;
import com.findit.repo.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class ModeratorService {

    private static final List<String> MODERATION_ACTIONS = List.of(
            "ITEM_FLAGGED", "ITEM_UNFLAGGED", "MOD_APPROVE", "MOD_REJECT", "MOD_RESTRICT",
            "CLAIM_DISPUTED", "DISPUTE_RESOLVED"
    );

    private final ItemRepository items;
    private final ClaimRepository claims;
    private final UserRepository users;
    private final ActivityLogRepository activityLogs;
    private final ItemService itemService;
    private final ActivityService activity;
    private final NotificationService notifications;

    public ModeratorService(
            ItemRepository items,
            ClaimRepository claims,
            UserRepository users,
            ActivityLogRepository activityLogs,
            ItemService itemService,
            ActivityService activity,
            NotificationService notifications
    ) {
        this.items = items;
        this.claims = claims;
        this.users = users;
        this.activityLogs = activityLogs;
        this.itemService = itemService;
        this.activity = activity;
        this.notifications = notifications;
    }

    public ModeratorStatsDto getStats() {
        long flaggedItems = items.countByFlaggedTrue();
        long restrictedItems = items.countByStatus(ItemStatus.RESTRICTED);
        long approvedModerations = items.countByModerationStatus(ModerationStatus.APPROVED);
        long rejectedModerations = items.countByModerationStatus(ModerationStatus.REJECTED);
        long disputedClaims = claims.countByDisputedTrue();
        long potentialDuplicates = detectDuplicates().size();
        long usersWithFlags = users.findAll().stream()
                .filter(u -> items.countByReporterEmailIgnoreCaseAndFlaggedTrue(u.getEmail()) > 0)
                .count();

        return new ModeratorStatsDto(
                flaggedItems,
                restrictedItems,
                approvedModerations,
                rejectedModerations,
                disputedClaims,
                potentialDuplicates,
                usersWithFlags
        );
    }

    public List<ItemDto> listItems(String filter) {
        List<Item> all = items.findAllByOrderByCreatedAtDesc();
        return all.stream()
                .filter(i -> {
                    if (filter == null || filter.isBlank() || "flagged".equalsIgnoreCase(filter)) {
                        return i.isFlagged() || i.getModerationStatus() == ModerationStatus.FLAGGED;
                    }
                    if ("restricted".equalsIgnoreCase(filter)) {
                        return i.getStatus() == ItemStatus.RESTRICTED || i.getModerationStatus() == ModerationStatus.RESTRICTED;
                    }
                    if ("reviewed".equalsIgnoreCase(filter)) {
                        return i.getModeratedAt() != null;
                    }
                    return true;
                })
                .map(itemService::toDto)
                .toList();
    }

    @Transactional
    public ItemDto reviewItem(Long itemId, ModerationReviewRequest req, User moderator) {
        Item item = itemService.findItem(itemId);
        String decision = req.decision().trim().toUpperCase();
        String reason = req.reason().trim();

        LocalDateTime now = LocalDateTime.now();
        item.setModeratedBy(moderator);
        item.setModeratedAt(now);
        item.setModerationNote(reason);
        item.setUpdatedAt(now);

        String action;
        String notifTitle;
        String notifMsg;

        switch (decision) {
            case "APPROVE" -> {
                item.setFlagged(false);
                item.setFlagReason(null);
                item.setModerationStatus(ModerationStatus.APPROVED);
                if (item.getStatus() == ItemStatus.RESTRICTED) {
                    item.setStatus(ItemStatus.OPEN);
                }
                action = "MOD_APPROVE";
                notifTitle = "Listing Approved by Moderator";
                notifMsg = "Your report \"" + item.getTitle() + "\" passed moderation review. Note: " + reason;
            }
            case "REJECT" -> {
                item.setFlagged(true);
                item.setModerationStatus(ModerationStatus.REJECTED);
                item.setStatus(ItemStatus.CLOSED);
                action = "MOD_REJECT";
                notifTitle = "Listing Rejected by Moderator";
                notifMsg = "Your report \"" + item.getTitle() + "\" was rejected. Reason: " + reason;
            }
            case "RESTRICT" -> {
                item.setFlagged(true);
                item.setModerationStatus(ModerationStatus.RESTRICTED);
                item.setStatus(ItemStatus.RESTRICTED);
                action = "MOD_RESTRICT";
                notifTitle = "Listing Restricted";
                notifMsg = "Your report \"" + item.getTitle() + "\" has been restricted. Reason: " + reason;
            }
            default -> throw ApiException.badRequest("Decision must be APPROVE, REJECT, or RESTRICT.");
        }

        Item saved = items.save(item);
        activity.log(moderator, action, "ITEM", saved.getId(),
                moderator.getFullName() + " marked \"" + saved.getTitle() + "\" as " + decision + " — " + reason);

        notifications.notifyUser(saved.getReporter(), notifTitle, notifMsg, "MODERATION", "ITEM", saved.getId());

        return itemService.toDto(saved);
    }

    public List<DuplicateGroupDto> detectDuplicates() {
        List<Item> all = items.findAllByOrderByCreatedAtDesc();
        Map<String, List<Item>> byKey = new LinkedHashMap<>();
        for (Item item : all) {
            String normalizedTitle = item.getTitle() == null ? "" : item.getTitle().toLowerCase().replaceAll("[^a-z0-9]", "");
            String prefix = normalizedTitle.length() > 10 ? normalizedTitle.substring(0, 10) : normalizedTitle;
            String key = item.getType().name() + "|" + item.getCategory().toLowerCase() + "|" + prefix;
            byKey.computeIfAbsent(key, k -> new ArrayList<>()).add(item);
        }

        List<DuplicateGroupDto> groups = new ArrayList<>();
        for (Map.Entry<String, List<Item>> entry : byKey.entrySet()) {
            if (entry.getValue().size() > 1) {
                Item first = entry.getValue().get(0);
                groups.add(new DuplicateGroupDto(
                        entry.getKey(),
                        "Similar " + first.getType() + " reports in " + first.getCategory() + " matching \"" + first.getTitle() + "\"",
                        entry.getValue().stream().map(itemService::toDto).toList()
                ));
            }
        }
        return groups;
    }

    public List<ClaimDto> listDisputedClaims() {
        return claims.findByDisputedTrueOrStatusOrderByCreatedAtDesc(ClaimStatus.DISPUTED)
                .stream()
                .map(ClaimDto::from)
                .toList();
    }

    @Transactional
    public ClaimDto resolveDisputedClaim(Long claimId, ModerationClaimResolveRequest req, User moderator) {
        Claim claim = claims.findById(claimId)
                .orElseThrow(() -> ApiException.notFound("Claim not found."));
        if (req.status() != ClaimStatus.APPROVED && req.status() != ClaimStatus.REJECTED) {
            throw ApiException.badRequest("Moderation resolution must be APPROVED or REJECTED.");
        }

        LocalDateTime now = LocalDateTime.now();
        claim.setStatus(req.status());
        claim.setDisputed(false);
        claim.setModerationNote(req.moderationNote().trim());
        claim.setModeratedBy(moderator);
        claim.setModeratedAt(now);
        Claim saved = claims.save(claim);

        Item item = claim.getItem();
        if (req.status() == ClaimStatus.APPROVED) {
            item.setStatus(ItemStatus.READY_FOR_HANDOVER);
        } else {
            long remaining = claims.countByItemIdAndStatus(item.getId(), ClaimStatus.PENDING);
            if (remaining == 0 && item.getStatus() == ItemStatus.CLAIM_PENDING) {
                item.setStatus(ItemStatus.OPEN);
            }
        }
        item.setUpdatedAt(now);
        items.save(item);

        activity.log(moderator, "DISPUTE_RESOLVED", "CLAIM", saved.getId(),
                moderator.getFullName() + " resolved disputed claim #" + saved.getId()
                        + " as " + req.status().name() + " — " + req.moderationNote().trim());

        notifications.notifyUser(claim.getClaimant(),
                "Disputed Claim Resolved",
                "Moderator resolved your claim for \"" + item.getTitle() + "\" as " + req.status().name()
                        + ". Feedback: " + req.moderationNote().trim(),
                "MODERATION", "CLAIM", saved.getId());

        return ClaimDto.from(saved);
    }

    public List<UserModerationSummaryDto> listUserRiskSummaries() {
        return users.findAllByOrderByCreatedAtDesc().stream()
                .map(u -> {
                    long totalReports = items.countByReporterEmailIgnoreCase(u.getEmail());
                    long flaggedReports = items.countByReporterEmailIgnoreCaseAndFlaggedTrue(u.getEmail());
                    long restrictedReports = items.findByReporterEmailIgnoreCaseOrderByCreatedAtDesc(u.getEmail())
                            .stream().filter(i -> i.getStatus() == ItemStatus.RESTRICTED).count();
                    long rejectedClaims = claims.countByClaimantEmailIgnoreCaseAndStatus(u.getEmail(), ClaimStatus.REJECTED);

                    String risk = "LOW";
                    if (restrictedReports > 0 || flaggedReports >= 2 || rejectedClaims >= 3) {
                        risk = "HIGH";
                    } else if (flaggedReports == 1 || rejectedClaims >= 1) {
                        risk = "MEDIUM";
                    }

                    return new UserModerationSummaryDto(
                            u.getId(), u.getFullName(), u.getEmail(), u.getRole(),
                            u.getDepartment(), u.isEnabled(), totalReports,
                            flaggedReports, restrictedReports, rejectedClaims, risk
                    );
                })
                .toList();
    }

    public List<ActivityLogDto> getModerationHistory() {
        return activityLogs.findTop50ByActionInOrderByCreatedAtDesc(MODERATION_ACTIONS)
                .stream()
                .map(ActivityLogDto::from)
                .toList();
    }
}

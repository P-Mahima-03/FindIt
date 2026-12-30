package com.findit.service;

import com.findit.dto.ClaimDtos.*;
import com.findit.exception.ApiException;
import com.findit.model.*;
import com.findit.repo.ClaimRepository;
import com.findit.repo.ItemRepository;
import com.findit.repo.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ClaimService {

    private final ClaimRepository claims;
    private final ItemRepository items;
    private final UserRepository users;
    private final ItemService itemService;
    private final ActivityService activity;
    private final NotificationService notifications;

    public ClaimService(
            ClaimRepository claims,
            ItemRepository items,
            UserRepository users,
            ItemService itemService,
            ActivityService activity,
            NotificationService notifications
    ) {
        this.claims = claims;
        this.items = items;
        this.users = users;
        this.itemService = itemService;
        this.activity = activity;
        this.notifications = notifications;
    }

    @Transactional
    public ClaimDto submitClaim(Long itemId, ClaimRequest req, User claimant) {
        Item item = itemService.findItem(itemId);

        if (item.getType() != ItemType.FOUND) {
            throw ApiException.badRequest("Claims can only be submitted for found items.");
        }
        if (item.getStatus() == ItemStatus.CLAIMED || item.getStatus() == ItemStatus.HANDED_OVER
                || item.getStatus() == ItemStatus.CLOSED || item.getStatus() == ItemStatus.RESTRICTED
                || item.getStatus() == ItemStatus.READY_FOR_HANDOVER) {
            throw ApiException.conflict("This item is not available for claims.");
        }
        if (itemService.isOwner(item, claimant)) {
            throw ApiException.badRequest("You cannot claim an item that you reported.");
        }

        boolean duplicate = claims.existsByItemIdAndClaimantEmailIgnoreCaseAndStatusIn(
                itemId, claimant.getEmail(), List.of(ClaimStatus.PENDING, ClaimStatus.APPROVED, ClaimStatus.DISPUTED, ClaimStatus.HANDED_OVER)
        );
        if (duplicate) {
            throw ApiException.conflict("You have already submitted an active claim for this item.");
        }

        if (req.proof() == null || req.proof().trim().length() < 10 || req.proof().trim().length() > 1200) {
            throw ApiException.badRequest("Provide between 10 and 1200 characters of ownership proof.");
        }
        Claim claim = new Claim();
        claim.setItem(item);
        claim.setClaimant(claimant);
        claim.setClaimantName(claimant.getFullName());
        claim.setClaimantEmail(claimant.getEmail());
        claim.setProof(req.proof().trim());
        claim.setStatus(ClaimStatus.PENDING);
        claim.setCreatedAt(LocalDateTime.now());
        Claim saved = claims.save(claim);

        item.setStatus(ItemStatus.CLAIM_PENDING);
        item.setUpdatedAt(LocalDateTime.now());
        items.save(item);

        activity.log(claimant, "CLAIM_SUBMITTED", "CLAIM", saved.getId(),
                claimant.getFullName() + " submitted a claim for \"" + item.getTitle() + "\".");

        notifications.notifyUser(item.getReporter(),
                "New Ownership Claim",
                claimant.getFullName() + " submitted a claim for \"" + item.getTitle() + "\".",
                "CLAIM", "CLAIM", saved.getId());

        return ClaimDto.from(saved);
    }

    public List<ClaimDto> getMyClaims(User user) {
        return claims.findByClaimantEmailIgnoreCaseOrderByCreatedAtDesc(user.getEmail())
                .stream()
                .map(ClaimDto::from)
                .toList();
    }

    public List<ClaimDto> getIncomingClaims(User user) {
        return claims.findByItemReporterEmailIgnoreCaseOrderByCreatedAtDesc(user.getEmail())
                .stream()
                .map(ClaimDto::from)
                .toList();
    }

    public List<ClaimDto> getClaimsForItem(Long itemId, User user) {
        Item item = itemService.findItem(itemId);
        if (user.getRole() != Role.ADMIN && user.getRole() != Role.STAFF && user.getRole() != Role.MODERATOR
                && !itemService.isOwner(item, user)) {
            throw ApiException.forbidden("Only the item reporter, staff, moderator, or an admin can view claims for this item.");
        }
        return claims.findByItemIdOrderByCreatedAtDesc(itemId)
                .stream()
                .map(ClaimDto::from)
                .toList();
    }

    public List<ClaimDto> getAllClaims() {
        return claims.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(ClaimDto::from)
                .toList();
    }

    @Transactional
    public ClaimDto reviewClaim(Long claimId, ClaimReviewRequest req, User reviewer) {
        Claim claim = claims.findById(claimId)
                .orElseThrow(() -> ApiException.notFound("Claim not found."));
        Item item = claim.getItem();

        if (reviewer.getRole() != Role.ADMIN && reviewer.getRole() != Role.STAFF && !itemService.isOwner(item, reviewer)) {
            throw ApiException.forbidden("Only the item reporter, staff, or an admin can review this claim.");
        }
        if (req.status() != ClaimStatus.APPROVED && req.status() != ClaimStatus.REJECTED) {
            throw ApiException.badRequest("Review decision must be APPROVED or REJECTED.");
        }
        if (claim.getStatus() != ClaimStatus.PENDING) {
            throw ApiException.conflict("This claim has already been reviewed.");
        }

        claim.setStatus(req.status());
        claim.setReviewNote(req.reviewNote() != null && !req.reviewNote().isBlank() ? req.reviewNote().trim() : null);
        claim.setReviewedBy(reviewer);
        claim.setReviewedAt(LocalDateTime.now());
        Claim saved = claims.save(claim);

        if (req.status() == ClaimStatus.APPROVED) {
            item.setStatus(ItemStatus.CLAIMED);
            List<Claim> others = claims.findByItemIdOrderByCreatedAtDesc(item.getId());
            for (Claim other : others) {
                if (!other.getId().equals(claim.getId()) && other.getStatus() == ClaimStatus.PENDING) {
                    other.setStatus(ClaimStatus.REJECTED);
                    other.setReviewNote("Another claim for this item was approved.");
                    other.setReviewedBy(reviewer);
                    other.setReviewedAt(LocalDateTime.now());
                    claims.save(other);
                }
            }
            notifications.notifyUser(claim.getClaimant(),
                    "Claim Approved",
                    "Your claim for \"" + item.getTitle() + "\" was approved! Contact the helpdesk for handover.",
                    "CLAIM", "CLAIM", saved.getId());
        } else {
            long remainingPending = claims.countByItemIdAndStatus(item.getId(), ClaimStatus.PENDING);
            if (remainingPending == 0 && item.getStatus() == ItemStatus.CLAIM_PENDING) {
                item.setStatus(item.isStaffVerified() ? ItemStatus.VERIFIED : ItemStatus.OPEN);
            }
            notifications.notifyUser(claim.getClaimant(),
                    "Claim Rejected",
                    "Your claim for \"" + item.getTitle() + "\" was rejected.",
                    "CLAIM", "CLAIM", saved.getId());
        }
        item.setUpdatedAt(LocalDateTime.now());
        items.save(item);

        activity.log(reviewer, "CLAIM_" + req.status().name(), "CLAIM", saved.getId(),
                reviewer.getFullName() + " " + req.status().name().toLowerCase() + " claim #" + saved.getId()
                        + " for \"" + item.getTitle() + "\".");

        return ClaimDto.from(saved);
    }

    @Transactional
    public ClaimDto disputeClaim(Long claimId, DisputeClaimRequest req, User user) {
        Claim claim = claims.findById(claimId)
                .orElseThrow(() -> ApiException.notFound("Claim not found."));
        boolean isClaimant = claim.getClaimantEmail().equalsIgnoreCase(user.getEmail());
        boolean isReporter = itemService.isOwner(claim.getItem(), user);
        if (!isClaimant && !isReporter && user.getRole() != Role.ADMIN && user.getRole() != Role.STAFF) {
            throw ApiException.forbidden("You are not authorized to dispute this claim.");
        }

        if (claim.isDisputed() || claim.getStatus() == ClaimStatus.HANDED_OVER) {
            throw ApiException.conflict("This claim cannot be disputed again or after handover.");
        }
        if (req.reason() == null || req.reason().trim().length() < 5 || req.reason().trim().length() > 500) {
            throw ApiException.badRequest("Provide between 5 and 500 characters of dispute reason.");
        }
        claim.setDisputed(true);
        claim.setDisputeReason(req.reason().trim());
        claim.setDisputedAt(LocalDateTime.now());
        if (claim.getStatus() == ClaimStatus.PENDING || claim.getStatus() == ClaimStatus.REJECTED) {
            claim.setStatus(ClaimStatus.DISPUTED);
        }
        Claim saved = claims.save(claim);

        activity.log(user, "CLAIM_DISPUTED", "CLAIM", saved.getId(),
                user.getFullName() + " escalated claim #" + saved.getId() + " for moderator review: " + req.reason().trim());

        for (User mod : users.findByRole(Role.MODERATOR)) {
            notifications.notifyUser(mod,
                    "Disputed Claim Escalated",
                    "Claim #" + saved.getId() + " for \"" + claim.getItem().getTitle() + "\" was disputed by " + user.getFullName() + ".",
                    "MODERATION", "CLAIM", saved.getId());
        }

        return ClaimDto.from(saved);
    }
}

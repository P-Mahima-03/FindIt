
package com.findit.service;

import com.findit.dto.ClaimDtos.*;
import com.findit.exception.ApiException;
import com.findit.model.*;
import com.findit.repo.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClaimServiceTest {

    @Mock ClaimRepository claims;
    @Mock ItemRepository items;
    @Mock UserRepository users;
    @Mock ItemService itemService;
    @Mock ActivityService activity;
    @Mock NotificationService notifications;

    @InjectMocks ClaimService service;

    private User user(String name, String email, Role role, long id) {
        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setRole(role);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private Item foundItem(User reporter) {
        Item item = new Item();
        ReflectionTestUtils.setField(item, "id", 10L);
        item.setTitle("Phone");
        item.setType(ItemType.FOUND);
        item.setStatus(ItemStatus.OPEN);
        item.setReporter(reporter);
        item.setReporterName(reporter.getFullName());
        item.setReporterEmail(reporter.getEmail());
        return item;
    }

    @Test
    void submitClaimCreatesPendingClaim() {
        User reporter = user("Reporter", "reporter@test.com", Role.STUDENT, 1L);
        User claimant = user("Claimant", "claimant@test.com", Role.STUDENT, 2L);
        Item item = foundItem(reporter);

        when(itemService.findItem(10L)).thenReturn(item);
        when(itemService.isOwner(item, claimant)).thenReturn(false);
        when(claims.existsByItemIdAndClaimantEmailIgnoreCaseAndStatusIn(
                eq(10L), eq(claimant.getEmail()), anyList())).thenReturn(false);
        when(claims.save(any(Claim.class))).thenAnswer(invocation -> {
            Claim saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 20L);
            return saved;
        });

        ClaimDto result = service.submitClaim(
                10L, new ClaimRequest("I know the phone case and its wallpaper"), claimant);

        assertEquals(ClaimStatus.PENDING, result.status());
        assertEquals("I know the phone case and its wallpaper", result.proof());
        assertEquals(ItemStatus.CLAIM_PENDING, item.getStatus());
        verify(items).save(item);
        verify(activity).log(eq(claimant), eq("CLAIM_SUBMITTED"),
                eq("CLAIM"), eq(20L), anyString());
        verify(notifications).notifyUser(eq(reporter), anyString(), anyString(),
                eq("CLAIM"), eq("CLAIM"), eq(20L));
    }

    @Test
    void rejectsClaimForReservedItem() {
        User claimant = user("Claimant", "claimant@test.com", Role.STUDENT, 2L);
        Item item = foundItem(user("Reporter", "reporter@test.com", Role.STUDENT, 1L));
        item.setStatus(ItemStatus.READY_FOR_HANDOVER);
        when(itemService.findItem(10L)).thenReturn(item);
        assertThrows(ApiException.class, () -> service.submitClaim(10L, new ClaimRequest("Detailed proof of ownership"), claimant));
        verifyNoInteractions(claims);
    }

    @Test
    void submitClaimRejectsLostItem() {
        User claimant = user("Claimant", "claimant@test.com", Role.STUDENT, 2L);
        Item item = new Item();
        item.setType(ItemType.LOST);

        when(itemService.findItem(10L)).thenReturn(item);

        assertThrows(ApiException.class, () -> service.submitClaim(
                10L, new ClaimRequest("I can prove this item belongs to me"), claimant));

        verifyNoInteractions(claims);
    }

    @Test
    void submitClaimRejectsDuplicateClaim() {
        User claimant = user("Claimant", "claimant@test.com", Role.STUDENT, 2L);
        Item item = new Item();
        item.setType(ItemType.FOUND);
        item.setStatus(ItemStatus.OPEN);

        when(itemService.findItem(10L)).thenReturn(item);
        when(itemService.isOwner(item, claimant)).thenReturn(false);
        when(claims.existsByItemIdAndClaimantEmailIgnoreCaseAndStatusIn(
                eq(10L), eq(claimant.getEmail()), anyList())).thenReturn(true);

        assertThrows(ApiException.class, () -> service.submitClaim(
                10L, new ClaimRequest("I know the item details"), claimant));

        verify(claims, never()).save(any());
    }

    @Test
    void getClaimsForItemRejectsUnauthorizedStudent() {
        User reporter = user("Reporter", "reporter@test.com", Role.STUDENT, 1L);
        User stranger = user("Stranger", "stranger@test.com", Role.STUDENT, 2L);
        Item item = foundItem(reporter);

        when(itemService.findItem(10L)).thenReturn(item);
        when(itemService.isOwner(item, stranger)).thenReturn(false);

        assertThrows(ApiException.class, () -> service.getClaimsForItem(10L, stranger));

        verify(claims, never()).findByItemIdOrderByCreatedAtDesc(10L);
    }

    @Test
    void getMyClaimsReturnsClaimDtos() {
        User claimant = user("Claimant", "claimant@test.com", Role.STUDENT, 2L);

        when(claims.findByClaimantEmailIgnoreCaseOrderByCreatedAtDesc(
                claimant.getEmail())).thenReturn(List.of());

        assertTrue(service.getMyClaims(claimant).isEmpty());
    }

    @Test
    void reviewClaimApprovesAndUpdatesItem() {
        User reviewer = user("Staff", "staff@test.com", Role.STAFF, 3L);
        User claimant = user("Claimant", "claimant@test.com", Role.STUDENT, 2L);
        User reporter = user("Reporter", "reporter@test.com", Role.STUDENT, 1L);
        Item item = foundItem(reporter);
        item.setStatus(ItemStatus.CLAIM_PENDING);

        Claim claim = new Claim();
        ReflectionTestUtils.setField(claim, "id", 20L);
        claim.setItem(item);
        claim.setClaimant(claimant);
        claim.setClaimantName(claimant.getFullName());
        claim.setClaimantEmail(claimant.getEmail());
        claim.setProof("Ownership proof details");
        claim.setStatus(ClaimStatus.PENDING);

        when(claims.findById(20L)).thenReturn(Optional.of(claim));
        when(claims.save(any(Claim.class))).thenAnswer(i -> i.getArgument(0));
        when(claims.findByItemIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(claim));

        ClaimDto result = service.reviewClaim(
                20L, new ClaimReviewRequest(ClaimStatus.APPROVED, "Verified"), reviewer);

        assertEquals(ClaimStatus.APPROVED, result.status());
        assertEquals(ItemStatus.CLAIMED, item.getStatus());
        verify(notifications).notifyUser(eq(claimant), eq("Claim Approved"),
                anyString(), eq("CLAIM"), eq("CLAIM"), eq(20L));
        verify(items).save(item);
    }

    @Test
    void reviewClaimRejectsInvalidDecision() {
        User reviewer = user("Staff", "staff@test.com", Role.STAFF, 3L);
        Claim claim = new Claim();
        Item item = new Item();
        claim.setItem(item);
        claim.setStatus(ClaimStatus.PENDING);

        when(claims.findById(20L)).thenReturn(Optional.of(claim));

        assertThrows(ApiException.class, () -> service.reviewClaim(
                20L, new ClaimReviewRequest(ClaimStatus.DISPUTED, null), reviewer));

        verify(claims, never()).save(any());
    }

    @Test
    void disputeClaimRecordsReason() {
        User claimant = user("Claimant", "claimant@test.com", Role.STUDENT, 2L);
        User reporter = user("Reporter", "reporter@test.com", Role.STUDENT, 1L);
        User moderator = user("Moderator", "mod@test.com", Role.MODERATOR, 3L);
        Item item = foundItem(reporter);

        Claim claim = new Claim();
        ReflectionTestUtils.setField(claim, "id", 20L);
        claim.setItem(item);
        claim.setClaimant(claimant);
        claim.setClaimantEmail(claimant.getEmail());
        claim.setClaimantName(claimant.getFullName());
        claim.setProof("Ownership proof details");
        claim.setStatus(ClaimStatus.PENDING);

        when(claims.findById(20L)).thenReturn(Optional.of(claim));
        when(claims.save(any(Claim.class))).thenAnswer(i -> i.getArgument(0));
        when(users.findByRole(Role.MODERATOR)).thenReturn(List.of(moderator));

        ClaimDto result = service.disputeClaim(
                20L, new DisputeClaimRequest("This decision is incorrect"), claimant);

        assertTrue(result.disputed());
        assertEquals("This decision is incorrect", result.disputeReason());
        assertEquals(ClaimStatus.DISPUTED, result.status());
        verify(notifications).notifyUser(eq(moderator), eq("Disputed Claim Escalated"),
                anyString(), eq("MODERATION"), eq("CLAIM"), eq(20L));
    }
}

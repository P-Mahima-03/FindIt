package com.findit.web;

import com.findit.dto.ClaimDtos.ClaimDto;
import com.findit.dto.DashboardDtos.ActivityLogDto;
import com.findit.dto.ItemDtos.ItemDto;
import com.findit.dto.RoleDtos.*;
import com.findit.security.CurrentUser;
import com.findit.service.ModeratorService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/moderator")
@PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
public class ModeratorController {

    private final ModeratorService moderatorService;
    private final CurrentUser currentUser;

    public ModeratorController(ModeratorService moderatorService, CurrentUser currentUser) {
        this.moderatorService = moderatorService;
        this.currentUser = currentUser;
    }

    @GetMapping("/stats")
    public ModeratorStatsDto stats() {
        return moderatorService.getStats();
    }

    @GetMapping("/items")
    public List<ItemDto> items(@RequestParam(required = false, defaultValue = "flagged") String filter) {
        return moderatorService.listItems(filter);
    }

    @PatchMapping("/items/{id}/review")
    public ItemDto reviewItem(@PathVariable Long id, @Valid @RequestBody ModerationReviewRequest req) {
        return moderatorService.reviewItem(id, req, currentUser.require());
    }

    @GetMapping("/duplicates")
    public List<DuplicateGroupDto> duplicates() {
        return moderatorService.detectDuplicates();
    }

    @GetMapping("/claims/disputed")
    public List<ClaimDto> disputedClaims() {
        return moderatorService.listDisputedClaims();
    }

    @PatchMapping("/claims/{id}/resolve")
    public ClaimDto resolveDispute(@PathVariable Long id, @Valid @RequestBody ModerationClaimResolveRequest req) {
        return moderatorService.resolveDisputedClaim(id, req, currentUser.require());
    }

    @GetMapping("/users")
    public List<UserModerationSummaryDto> userRiskSummaries() {
        return moderatorService.listUserRiskSummaries();
    }

    @GetMapping("/activity")
    public List<ActivityLogDto> activity() {
        return moderatorService.getModerationHistory();
    }
}

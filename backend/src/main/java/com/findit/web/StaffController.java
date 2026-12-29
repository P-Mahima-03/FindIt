package com.findit.web;

import com.findit.dto.ClaimDtos.ClaimDto;
import com.findit.dto.ClaimDtos.ClaimReviewRequest;
import com.findit.dto.DashboardDtos.ActivityLogDto;
import com.findit.dto.ItemDtos.ItemDto;
import com.findit.dto.RoleDtos.*;
import com.findit.security.CurrentUser;
import com.findit.service.StaffService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/staff")
@PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
public class StaffController {

    private final StaffService staffService;
    private final CurrentUser currentUser;

    public StaffController(StaffService staffService, CurrentUser currentUser) {
        this.staffService = staffService;
        this.currentUser = currentUser;
    }

    @GetMapping("/stats")
    public StaffStatsDto stats() {
        return staffService.getStats();
    }

    @GetMapping("/items")
    public List<ItemDto> items(@RequestParam(required = false, defaultValue = "all") String filter) {
        return staffService.listItems(filter);
    }

    @PatchMapping("/items/{id}/verify")
    public ItemDto verifyItem(@PathVariable Long id, @RequestBody(required = false) StaffVerifyRequest req) {
        return staffService.verifyItem(id, req, currentUser.require());
    }

    @PatchMapping("/items/{id}/status")
    public ItemDto updateStatus(@PathVariable Long id, @Valid @RequestBody StaffStatusRequest req) {
        return staffService.updateItemStatus(id, req, currentUser.require());
    }

    @PatchMapping("/items/{id}/handover")
    public ItemDto handoverItem(@PathVariable Long id, @Valid @RequestBody StaffHandoverRequest req) {
        return staffService.completeItemHandover(id, req, currentUser.require());
    }

    @GetMapping("/claims")
    public List<ClaimDto> claims() {
        return staffService.listClaims();
    }

    @PatchMapping("/claims/{id}/review")
    public ClaimDto reviewClaim(@PathVariable Long id, @Valid @RequestBody ClaimReviewRequest req) {
        return staffService.reviewClaim(id, req, currentUser.require());
    }

    @PostMapping("/claims/{id}/handover")
    public ClaimDto handoverClaim(@PathVariable Long id, @Valid @RequestBody StaffHandoverRequest req) {
        return staffService.handoverClaim(id, req, currentUser.require());
    }

    @GetMapping("/handovers")
    public List<ClaimDto> handovers() {
        return staffService.listHandovers();
    }

    @GetMapping("/activity")
    public List<ActivityLogDto> activity() {
        return staffService.getActivityHistory();
    }
}

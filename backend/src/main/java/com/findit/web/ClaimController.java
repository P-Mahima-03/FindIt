package com.findit.web;

import com.findit.dto.ClaimDtos.*;
import com.findit.security.CurrentUser;
import com.findit.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ClaimController {

    private final ClaimService claimService;
    private final CurrentUser currentUser;

    public ClaimController(ClaimService claimService, CurrentUser currentUser) {
        this.claimService = claimService;
        this.currentUser = currentUser;
    }

    @PostMapping("/items/{itemId}/claims")
    @ResponseStatus(HttpStatus.CREATED)
    public ClaimDto submit(@PathVariable Long itemId, @Valid @RequestBody ClaimRequest request) {
        return claimService.submitClaim(itemId, request, currentUser.require());
    }

    @GetMapping("/claims/my")
    public List<ClaimDto> myClaims() {
        return claimService.getMyClaims(currentUser.require());
    }

    @GetMapping("/claims/incoming")
    public List<ClaimDto> incomingClaims() {
        return claimService.getIncomingClaims(currentUser.require());
    }

    @GetMapping("/items/{itemId}/claims")
    public List<ClaimDto> claimsForItem(@PathVariable Long itemId) {
        return claimService.getClaimsForItem(itemId, currentUser.require());
    }

    @PatchMapping("/claims/{id}/review")
    public ClaimDto review(@PathVariable Long id, @Valid @RequestBody ClaimReviewRequest request) {
        return claimService.reviewClaim(id, request, currentUser.require());
    }

    @PostMapping("/claims/{id}/dispute")
    public ClaimDto dispute(@PathVariable Long id, @Valid @RequestBody DisputeClaimRequest request) {
        return claimService.disputeClaim(id, request, currentUser.require());
    }

    @GetMapping("/claims")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF', 'MODERATOR')")
    public List<ClaimDto> all() {
        return claimService.getAllClaims();
    }
}

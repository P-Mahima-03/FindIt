package com.findit.web;

import com.findit.dto.ClaimDtos.*;
import com.findit.model.User;
import com.findit.security.CurrentUser;
import com.findit.service.ClaimService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClaimControllerTest {

    @Mock
    private ClaimService claimService;

    @Mock
    private CurrentUser currentUser;

    @Mock
    private User user;

    @InjectMocks
    private ClaimController claimController;

    @Test
    void submitDelegatesToServiceAndReturnsClaim() {
        ClaimRequest request = new ClaimRequest("I have proof of ownership");
        ClaimDto expected = mock(ClaimDto.class);
        when(currentUser.require()).thenReturn(user);
        when(claimService.submitClaim(10L, request, user)).thenReturn(expected);

        assertSame(expected, claimController.submit(10L, request));

        verify(claimService).submitClaim(10L, request, user);
    }

    @Test
    void myClaimsReturnsCurrentUsersClaims() {
        List<ClaimDto> expected = List.of(mock(ClaimDto.class));
        when(currentUser.require()).thenReturn(user);
        when(claimService.getMyClaims(user)).thenReturn(expected);

        assertSame(expected, claimController.myClaims());

        verify(claimService).getMyClaims(user);
    }

    @Test
    void incomingClaimsReturnsServiceResult() {
        List<ClaimDto> expected = List.of(mock(ClaimDto.class));
        when(currentUser.require()).thenReturn(user);
        when(claimService.getIncomingClaims(user)).thenReturn(expected);

        assertSame(expected, claimController.incomingClaims());

        verify(claimService).getIncomingClaims(user);
    }

    @Test
    void claimsForItemPassesItemIdAndCurrentUser() {
        List<ClaimDto> expected = List.of(mock(ClaimDto.class));
        when(currentUser.require()).thenReturn(user);
        when(claimService.getClaimsForItem(10L, user)).thenReturn(expected);

        assertSame(expected, claimController.claimsForItem(10L));

        verify(claimService).getClaimsForItem(10L, user);
    }

    @Test
    void reviewDelegatesRequestAndReturnsUpdatedClaim() {
        ClaimReviewRequest request = new ClaimReviewRequest(null, "Reviewed");
        ClaimDto expected = mock(ClaimDto.class);
        when(currentUser.require()).thenReturn(user);
        when(claimService.reviewClaim(5L, request, user)).thenReturn(expected);

        assertSame(expected, claimController.review(5L, request));

        verify(claimService).reviewClaim(5L, request, user);
    }

    @Test
    void disputeDelegatesRequestAndReturnsUpdatedClaim() {
        DisputeClaimRequest request = new DisputeClaimRequest("Ownership is disputed");
        ClaimDto expected = mock(ClaimDto.class);
        when(currentUser.require()).thenReturn(user);
        when(claimService.disputeClaim(5L, request, user)).thenReturn(expected);

        assertSame(expected, claimController.dispute(5L, request));

        verify(claimService).disputeClaim(5L, request, user);
    }

    @Test
    void allReturnsAllClaims() {
        List<ClaimDto> expected = List.of(mock(ClaimDto.class));
        when(claimService.getAllClaims()).thenReturn(expected);

        assertSame(expected, claimController.all());

        verify(claimService).getAllClaims();
        verifyNoInteractions(currentUser);
    }
}

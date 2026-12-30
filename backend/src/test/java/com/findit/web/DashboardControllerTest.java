package com.findit.web;

import com.findit.model.User;
import com.findit.security.CurrentUser;
import com.findit.service.DashboardService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardControllerTest {

    @Mock
    private DashboardService dashboardService;

    @Mock
    private CurrentUser currentUser;

    @Mock
    private User user;

    @InjectMocks
    private DashboardController dashboardController;

    @Test
    void statsUsesCurrentUserAndReturnsDashboardData() {
        var expected = mock(com.findit.dto.DashboardDtos.DashboardStatsDto.class);
        when(currentUser.require()).thenReturn(user);
        when(dashboardService.getStats(user)).thenReturn(expected);

        var result = dashboardController.stats();

        assertSame(expected, result);
        verify(currentUser).require();
        verify(dashboardService).getStats(user);
    }

    @Test
    void statsCallsCurrentUserOnlyOnce() {
        when(currentUser.require()).thenReturn(user);
        when(dashboardService.getStats(user)).thenReturn(null);

        dashboardController.stats();

        verify(currentUser, times(1)).require();
        verify(dashboardService, times(1)).getStats(user);
    }
}

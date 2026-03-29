package com.frauddetect.controller;

import com.frauddetect.dto.AlertResponse;
import com.frauddetect.dto.DashboardStatsResponse;
import com.frauddetect.service.AlertService;
import com.frauddetect.service.DashboardService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardControllerTest {

    @Mock
    private DashboardService dashboardService;

    @Mock
    private AlertService alertService;

    @InjectMocks
    private DashboardController dashboardController;

    @Test
    void getStatsReturnsData() {
        DashboardStatsResponse stats = new DashboardStatsResponse(5000, 42, 0.008, 5, 12, 8, 3);
        when(dashboardService.getStats()).thenReturn(stats);

        ResponseEntity<DashboardStatsResponse> result = dashboardController.getStats();
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().totalTransactionsToday()).isEqualTo(5000);
        assertThat(result.getBody().activeAlerts()).isEqualTo(42);
    }

    @Test
    void getRiskDistribution() {
        when(dashboardService.getRiskDistribution()).thenReturn(List.of(
            Map.of("riskLevel", "CRITICAL", "count", 5),
            Map.of("riskLevel", "HIGH", "count", 12)
        ));

        ResponseEntity<List<Map<String, Object>>> result = dashboardController.getRiskDistribution();
        assertThat(result.getBody()).hasSize(2);
    }

    @Test
    void getThroughput() {
        when(dashboardService.getThroughput()).thenReturn(List.of(
            Map.of("hour", "2024-01-01T00:00:00Z", "transactions", 120, "alerts", 3)
        ));

        ResponseEntity<List<Map<String, Object>>> result = dashboardController.getThroughput();
        assertThat(result.getBody()).isNotEmpty();
    }

    @Test
    void getRecentAlerts() {
        AlertResponse alert = new AlertResponse(
            UUID.randomUUID(), UUID.randomUUID(), "HIGH", BigDecimal.valueOf(0.7),
            "OPEN", BigDecimal.valueOf(300), "MCH001", "USR001", 300, null, Instant.now()
        );
        when(alertService.getRecentAlerts(10)).thenReturn(List.of(alert));

        ResponseEntity<List<AlertResponse>> result = dashboardController.getRecentAlerts();
        assertThat(result.getBody()).hasSize(1);
    }
}

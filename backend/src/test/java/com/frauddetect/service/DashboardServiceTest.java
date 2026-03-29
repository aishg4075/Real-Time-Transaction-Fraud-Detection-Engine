package com.frauddetect.service;

import com.frauddetect.dto.DashboardStatsResponse;
import com.frauddetect.repository.AlertRepository;
import com.frauddetect.repository.TransactionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Unit tests for DashboardService.
 */
@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private TransactionRepository txnRepo;

    @Mock
    private AlertRepository alertRepo;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    @DisplayName("getStats() returns response with all fields populated from repository counts")
    void testGetStatsReturnsAllFields() {
        when(txnRepo.countSince(any(Instant.class))).thenReturn(500L);
        when(alertRepo.countByStatus("OPEN")).thenReturn(10L);
        when(alertRepo.countByStatus("INVESTIGATING")).thenReturn(5L);
        when(alertRepo.countAll()).thenReturn(30L);
        when(alertRepo.countByStatus("CONFIRMED_FRAUD")).thenReturn(8L);
        when(alertRepo.countByStatus("FALSE_POSITIVE")).thenReturn(12L);
        when(alertRepo.countByRiskLevel("CRITICAL")).thenReturn(3L);
        when(alertRepo.countByRiskLevel("HIGH")).thenReturn(7L);

        DashboardStatsResponse stats = dashboardService.getStats();

        assertNotNull(stats, "Stats response should not be null");
        assertEquals(500L, stats.totalTransactionsToday(), "Total transactions today");
        assertEquals(15L, stats.activeAlerts(), "Active alerts = OPEN + INVESTIGATING");
        // fraudRate = totalAlerts / totalTxnToday = 30 / 500 = 0.06
        assertEquals(0.06, stats.fraudRate(), 0.001, "Fraud rate = totalAlerts / totalTxnToday");
        assertEquals(3L, stats.criticalAlerts(), "Critical alerts count");
        assertEquals(7L, stats.highAlerts(), "High alerts count");
        assertEquals(8L, stats.confirmedFraud(), "Confirmed fraud count");
        assertEquals(12L, stats.falsePositives(), "False positives count");
    }

    @Test
    @DisplayName("getStats() with no data returns zeroed stats and 0.0 fraud rate")
    void testGetStatsWithNoData() {
        when(txnRepo.countSince(any(Instant.class))).thenReturn(0L);
        when(alertRepo.countByStatus("OPEN")).thenReturn(0L);
        when(alertRepo.countByStatus("INVESTIGATING")).thenReturn(0L);
        when(alertRepo.countAll()).thenReturn(0L);
        when(alertRepo.countByStatus("CONFIRMED_FRAUD")).thenReturn(0L);
        when(alertRepo.countByStatus("FALSE_POSITIVE")).thenReturn(0L);
        when(alertRepo.countByRiskLevel("CRITICAL")).thenReturn(0L);
        when(alertRepo.countByRiskLevel("HIGH")).thenReturn(0L);

        DashboardStatsResponse stats = dashboardService.getStats();

        assertNotNull(stats, "Stats response should not be null even with no data");
        assertEquals(0L, stats.totalTransactionsToday());
        assertEquals(0L, stats.activeAlerts());
        assertEquals(0.0, stats.fraudRate(), 0.001,
                "Fraud rate should be 0.0 when there are no transactions (avoids division by zero)");
        assertEquals(0L, stats.criticalAlerts());
        assertEquals(0L, stats.highAlerts());
        assertEquals(0L, stats.confirmedFraud());
        assertEquals(0L, stats.falsePositives());
    }

    @Test
    @DisplayName("getRiskDistribution() returns exactly 4 risk levels: CRITICAL, HIGH, MEDIUM, LOW")
    void testGetRiskDistributionReturns4Levels() {
        when(alertRepo.countByRiskLevel("CRITICAL")).thenReturn(5L);
        when(alertRepo.countByRiskLevel("HIGH")).thenReturn(12L);
        when(alertRepo.countByRiskLevel("MEDIUM")).thenReturn(20L);
        when(alertRepo.countByRiskLevel("LOW")).thenReturn(8L);

        List<Map<String, Object>> distribution = dashboardService.getRiskDistribution();

        assertNotNull(distribution, "Distribution list should not be null");
        assertEquals(4, distribution.size(), "Should return exactly 4 risk level entries");

        // Verify each entry has the correct structure and values
        assertEquals("CRITICAL", distribution.get(0).get("riskLevel"));
        assertEquals(5L, distribution.get(0).get("count"));

        assertEquals("HIGH", distribution.get(1).get("riskLevel"));
        assertEquals(12L, distribution.get(1).get("count"));

        assertEquals("MEDIUM", distribution.get(2).get("riskLevel"));
        assertEquals(20L, distribution.get(2).get("count"));

        assertEquals("LOW", distribution.get(3).get("riskLevel"));
        assertEquals(8L, distribution.get(3).get("count"));
    }

    @Test
    @DisplayName("getThroughput() returns exactly 24 hourly data points")
    void testGetThroughputReturns24Hours() {
        // countSince is called for each hourStart and hourEnd in the 24-hour loop.
        // Return a constant value so the subtraction logic works predictably.
        when(txnRepo.countSince(any(Instant.class))).thenReturn(100L);
        when(alertRepo.countSince(any(Instant.class))).thenReturn(10L);

        List<Map<String, Object>> throughput = dashboardService.getThroughput();

        assertNotNull(throughput, "Throughput list should not be null");
        assertEquals(24, throughput.size(), "Should return exactly 24 hourly data points");

        // Verify each entry has the expected keys
        for (Map<String, Object> entry : throughput) {
            assertTrue(entry.containsKey("hour"), "Each entry should have 'hour' key");
            assertTrue(entry.containsKey("transactions"), "Each entry should have 'transactions' key");
            assertTrue(entry.containsKey("alerts"), "Each entry should have 'alerts' key");

            // Since countSince returns the same value for both hourStart and hourEnd,
            // the difference is 0 and Math.max(0, 0) = 0
            long txnCount = ((Number) entry.get("transactions")).longValue();
            long alertCount = ((Number) entry.get("alerts")).longValue();
            assertTrue(txnCount >= 0, "Transaction count should be non-negative");
            assertTrue(alertCount >= 0, "Alert count should be non-negative");
        }
    }
}

package com.frauddetect.service;

import com.frauddetect.dto.DashboardStatsResponse;
import com.frauddetect.repository.AlertRepository;
import com.frauddetect.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class DashboardService {

    private final TransactionRepository txnRepo;
    private final AlertRepository alertRepo;

    public DashboardService(TransactionRepository txnRepo, AlertRepository alertRepo) {
        this.txnRepo = txnRepo;
        this.alertRepo = alertRepo;
    }

    public DashboardStatsResponse getStats() {
        Instant todayStart = Instant.now().truncatedTo(ChronoUnit.DAYS);

        long totalTxnToday = txnRepo.countSince(todayStart);
        long activeAlerts = alertRepo.countByStatus("OPEN") + alertRepo.countByStatus("INVESTIGATING");
        long totalAlerts = alertRepo.countAll();
        long confirmedFraud = alertRepo.countByStatus("CONFIRMED_FRAUD");
        long falsePositives = alertRepo.countByStatus("FALSE_POSITIVE");
        long criticalAlerts = alertRepo.countByRiskLevel("CRITICAL");
        long highAlerts = alertRepo.countByRiskLevel("HIGH");

        double fraudRate = totalTxnToday > 0 ? (double) totalAlerts / totalTxnToday : 0.0;

        return new DashboardStatsResponse(
            totalTxnToday, activeAlerts, fraudRate,
            criticalAlerts, highAlerts, confirmedFraud, falsePositives
        );
    }

    public List<Map<String, Object>> getRiskDistribution() {
        List<Map<String, Object>> distribution = new ArrayList<>();
        for (String level : List.of("CRITICAL", "HIGH", "MEDIUM", "LOW")) {
            long count = alertRepo.countByRiskLevel(level);
            distribution.add(Map.of("riskLevel", level, "count", count));
        }
        return distribution;
    }

    public List<Map<String, Object>> getThroughput() {
        // Return hourly transaction counts for last 24 hours
        List<Map<String, Object>> data = new ArrayList<>();
        Instant now = Instant.now();

        for (int i = 23; i >= 0; i--) {
            Instant hourStart = now.minus(i + 1, ChronoUnit.HOURS).truncatedTo(ChronoUnit.HOURS);
            Instant hourEnd = now.minus(i, ChronoUnit.HOURS).truncatedTo(ChronoUnit.HOURS);

            long txnCount = txnRepo.countSince(hourStart) - txnRepo.countSince(hourEnd);
            long alertCount = alertRepo.countSince(hourStart) - alertRepo.countSince(hourEnd);

            data.add(Map.of(
                "hour", hourStart.toString(),
                "transactions", Math.max(0, txnCount),
                "alerts", Math.max(0, alertCount)
            ));
        }
        return data;
    }
}

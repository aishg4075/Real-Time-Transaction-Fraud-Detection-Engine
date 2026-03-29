package com.frauddetect.dto;

public record DashboardStatsResponse(
    long totalTransactionsToday,
    long activeAlerts,
    double fraudRate,
    long criticalAlerts,
    long highAlerts,
    long confirmedFraud,
    long falsePositives
) {}

package com.frauddetect.controller;

import com.frauddetect.dto.AlertResponse;
import com.frauddetect.dto.DashboardStatsResponse;
import com.frauddetect.service.AlertService;
import com.frauddetect.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final AlertService alertService;

    public DashboardController(DashboardService dashboardService, AlertService alertService) {
        this.dashboardService = dashboardService;
        this.alertService = alertService;
    }

    @GetMapping("/stats")
    public ResponseEntity<DashboardStatsResponse> getStats() {
        return ResponseEntity.ok(dashboardService.getStats());
    }

    @GetMapping("/risk-distribution")
    public ResponseEntity<List<Map<String, Object>>> getRiskDistribution() {
        return ResponseEntity.ok(dashboardService.getRiskDistribution());
    }

    @GetMapping("/throughput")
    public ResponseEntity<List<Map<String, Object>>> getThroughput() {
        return ResponseEntity.ok(dashboardService.getThroughput());
    }

    @GetMapping("/recent-alerts")
    public ResponseEntity<List<AlertResponse>> getRecentAlerts() {
        return ResponseEntity.ok(alertService.getRecentAlerts(10));
    }
}

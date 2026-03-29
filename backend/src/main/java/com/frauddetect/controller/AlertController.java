package com.frauddetect.controller;

import com.frauddetect.dto.AlertDetailResponse;
import com.frauddetect.dto.AlertResponse;
import com.frauddetect.dto.PagedResponse;
import com.frauddetect.service.AlertService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<AlertResponse>> getAlerts(
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String riskLevel,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(alertService.getAlerts(status, riskLevel, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AlertDetailResponse> getAlertDetail(@PathVariable UUID id) {
        return ResponseEntity.ok(alertService.getAlertDetail(id));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<Void> updateStatus(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        alertService.updateStatus(id, body.get("status"));
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> assignAlert(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        alertService.assignAlert(id, UUID.fromString(body.get("assignedTo")));
        return ResponseEntity.ok().build();
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Long>> getStats() {
        return ResponseEntity.ok(alertService.getAlertStats());
    }
}

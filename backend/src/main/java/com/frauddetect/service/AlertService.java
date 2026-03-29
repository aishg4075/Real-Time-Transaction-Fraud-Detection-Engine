package com.frauddetect.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.frauddetect.dto.AlertDetailResponse;
import com.frauddetect.dto.AlertResponse;
import com.frauddetect.dto.PagedResponse;
import com.frauddetect.exception.ResourceNotFoundException;
import com.frauddetect.model.FraudAlert;
import com.frauddetect.model.Transaction;
import com.frauddetect.repository.AlertRepository;
import com.frauddetect.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.StreamSupport;

@Service
public class AlertService {

    private final AlertRepository alertRepo;
    private final TransactionRepository txnRepo;
    private final ObjectMapper objectMapper;

    public AlertService(AlertRepository alertRepo, TransactionRepository txnRepo,
                        ObjectMapper objectMapper) {
        this.alertRepo = alertRepo;
        this.txnRepo = txnRepo;
        this.objectMapper = objectMapper;
    }

    public PagedResponse<AlertResponse> getAlerts(String status, String riskLevel, int page, int size) {
        int offset = page * size;
        List<FraudAlert> alerts;
        long total;

        if (status != null && !status.isBlank()) {
            alerts = alertRepo.findByStatus(status, size, offset);
            total = alertRepo.countByStatus(status);
        } else if (riskLevel != null && !riskLevel.isBlank()) {
            alerts = alertRepo.findByRiskLevel(riskLevel, size, offset);
            total = alertRepo.countByRiskLevel(riskLevel);
        } else {
            alerts = alertRepo.findAllPaged(size, offset);
            total = alertRepo.countAll();
        }

        List<AlertResponse> content = alerts.stream().map(this::toAlertResponse).toList();
        int totalPages = (int) Math.ceil((double) total / size);

        return new PagedResponse<>(content, total, totalPages, page, size);
    }

    public AlertDetailResponse getAlertDetail(UUID id) {
        FraudAlert alert = alertRepo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Alert not found: " + id));

        Transaction txn = txnRepo.findById(alert.transactionId())
            .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));

        Map<String, Object> featureSummary = parseFeatureSummary(alert.featureSummary());

        return new AlertDetailResponse(
            alert.id(), alert.riskLevel(), alert.riskScore(), alert.mlScore(),
            alert.status(),
            alert.ruleFlags() != null && !alert.ruleFlags().isBlank()
                ? Arrays.asList(alert.ruleFlags().split(",")) : List.of(),
            featureSummary, alert.contextSummary(), alert.priorityRank(),
            alert.assignedTo(), alert.reviewedAt(), alert.createdAt(),
            AlertDetailResponse.TransactionInfo.from(txn)
        );
    }

    public void updateStatus(UUID id, String status) {
        if (!alertRepo.existsById(id)) {
            throw new ResourceNotFoundException("Alert not found: " + id);
        }
        alertRepo.updateStatus(id, status);
    }

    public void assignAlert(UUID id, UUID assignedTo) {
        if (!alertRepo.existsById(id)) {
            throw new ResourceNotFoundException("Alert not found: " + id);
        }
        alertRepo.assignTo(id, assignedTo);
    }

    public Map<String, Long> getAlertStats() {
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("total", alertRepo.countAll());
        stats.put("open", alertRepo.countByStatus("OPEN"));
        stats.put("investigating", alertRepo.countByStatus("INVESTIGATING"));
        stats.put("confirmed_fraud", alertRepo.countByStatus("CONFIRMED_FRAUD"));
        stats.put("false_positive", alertRepo.countByStatus("FALSE_POSITIVE"));
        stats.put("dismissed", alertRepo.countByStatus("DISMISSED"));
        stats.put("critical", alertRepo.countByRiskLevel("CRITICAL"));
        stats.put("high", alertRepo.countByRiskLevel("HIGH"));
        stats.put("medium", alertRepo.countByRiskLevel("MEDIUM"));
        stats.put("low", alertRepo.countByRiskLevel("LOW"));
        return stats;
    }

    public List<AlertResponse> getRecentAlerts(int limit) {
        return alertRepo.findRecent(limit).stream().map(this::toAlertResponse).toList();
    }

    private AlertResponse toAlertResponse(FraudAlert alert) {
        Transaction txn = txnRepo.findById(alert.transactionId()).orElse(null);
        return new AlertResponse(
            alert.id(), alert.transactionId(), alert.riskLevel(), alert.riskScore(),
            alert.status(),
            txn != null ? txn.amount() : null,
            txn != null ? txn.merchantId() : null,
            txn != null ? txn.userRef() : null,
            alert.priorityRank(), alert.assignedTo(), alert.createdAt()
        );
    }

    private Map<String, Object> parseFeatureSummary(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }
}

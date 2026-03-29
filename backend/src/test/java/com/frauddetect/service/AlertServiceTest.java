package com.frauddetect.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.frauddetect.dto.AlertDetailResponse;
import com.frauddetect.dto.AlertResponse;
import com.frauddetect.dto.PagedResponse;
import com.frauddetect.exception.ResourceNotFoundException;
import com.frauddetect.model.FraudAlert;
import com.frauddetect.model.Transaction;
import com.frauddetect.repository.AlertRepository;
import com.frauddetect.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock
    private AlertRepository alertRepo;

    @Mock
    private TransactionRepository txnRepo;

    private AlertService alertService;

    private UUID alertId;
    private UUID txnId;

    @BeforeEach
    void setUp() {
        alertService = new AlertService(alertRepo, txnRepo, new ObjectMapper());
        alertId = UUID.randomUUID();
        txnId = UUID.randomUUID();
    }

    private FraudAlert createAlert(UUID id, UUID transactionId, String riskLevel, String status) {
        return new FraudAlert(
                id, transactionId, riskLevel, BigDecimal.valueOf(0.75), BigDecimal.valueOf(0.80),
                "AMOUNT_EXCEEDS_THRESHOLD", "{\"amount_zscore\": 3.5}",
                "High risk transaction", status, null, null, null,
                1, Instant.now(), Instant.now()
        );
    }

    private Transaction createTransaction(UUID id) {
        return new Transaction(
                id, "TXN001", "USR001", "MCH001", BigDecimal.valueOf(5000), "USD",
                "USA", "New York", BigDecimal.valueOf(40.7128), BigDecimal.valueOf(-74.0060),
                "online", "credit", false, Instant.now(), null
        );
    }

    @Test
    @DisplayName("getAlerts returns paginated results")
    void getAlertsReturnsPaginatedResults() {
        FraudAlert alert1 = createAlert(UUID.randomUUID(), txnId, "HIGH", "OPEN");
        FraudAlert alert2 = createAlert(UUID.randomUUID(), txnId, "MEDIUM", "OPEN");

        when(alertRepo.findAllPaged(20, 0)).thenReturn(List.of(alert1, alert2));
        when(alertRepo.countAll()).thenReturn(2L);
        when(txnRepo.findById(any(UUID.class))).thenReturn(Optional.of(createTransaction(txnId)));

        PagedResponse<AlertResponse> response = alertService.getAlerts(null, null, 0, 20);

        assertNotNull(response);
        assertEquals(2, response.content().size());
        assertEquals(2L, response.totalElements());
        assertEquals(1, response.totalPages());
        assertEquals(0, response.page());
        assertEquals(20, response.size());
    }

    @Test
    @DisplayName("getAlertDetail returns detail for valid ID")
    void getAlertDetailWithValidId() {
        FraudAlert alert = createAlert(alertId, txnId, "HIGH", "OPEN");
        Transaction txn = createTransaction(txnId);

        when(alertRepo.findById(alertId)).thenReturn(Optional.of(alert));
        when(txnRepo.findById(txnId)).thenReturn(Optional.of(txn));

        AlertDetailResponse detail = alertService.getAlertDetail(alertId);

        assertNotNull(detail);
        assertEquals(alertId, detail.id());
        assertEquals("HIGH", detail.riskLevel());
        assertEquals("OPEN", detail.status());
        assertNotNull(detail.transaction());
        assertEquals("TXN001", detail.transaction().transactionId());
    }

    @Test
    @DisplayName("updateStatus updates the alert status")
    void updateStatusUpdatesAlert() {
        when(alertRepo.existsById(alertId)).thenReturn(true);

        assertDoesNotThrow(() -> alertService.updateStatus(alertId, "INVESTIGATING"));
        verify(alertRepo).updateStatus(alertId, "INVESTIGATING");
    }

    @Test
    @DisplayName("getAlertStats returns counts for all status categories")
    void getAlertStatsReturnsCounts() {
        when(alertRepo.countAll()).thenReturn(100L);
        when(alertRepo.countByStatus("OPEN")).thenReturn(40L);
        when(alertRepo.countByStatus("INVESTIGATING")).thenReturn(20L);
        when(alertRepo.countByStatus("CONFIRMED_FRAUD")).thenReturn(15L);
        when(alertRepo.countByStatus("FALSE_POSITIVE")).thenReturn(10L);
        when(alertRepo.countByStatus("DISMISSED")).thenReturn(15L);
        when(alertRepo.countByRiskLevel("CRITICAL")).thenReturn(5L);
        when(alertRepo.countByRiskLevel("HIGH")).thenReturn(25L);
        when(alertRepo.countByRiskLevel("MEDIUM")).thenReturn(40L);
        when(alertRepo.countByRiskLevel("LOW")).thenReturn(30L);

        Map<String, Long> stats = alertService.getAlertStats();

        assertNotNull(stats);
        assertEquals(100L, stats.get("total"));
        assertEquals(40L, stats.get("open"));
        assertEquals(20L, stats.get("investigating"));
        assertEquals(15L, stats.get("confirmed_fraud"));
        assertEquals(10L, stats.get("false_positive"));
        assertEquals(15L, stats.get("dismissed"));
        assertEquals(5L, stats.get("critical"));
        assertEquals(25L, stats.get("high"));
        assertEquals(40L, stats.get("medium"));
        assertEquals(30L, stats.get("low"));
    }
}

package com.frauddetect.controller;

import com.frauddetect.dto.AlertDetailResponse;
import com.frauddetect.dto.AlertResponse;
import com.frauddetect.dto.PagedResponse;
import com.frauddetect.exception.ResourceNotFoundException;
import com.frauddetect.service.AlertService;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertControllerTest {

    @Mock
    private AlertService alertService;

    @InjectMocks
    private AlertController alertController;

    @Test
    void getAlertsReturnsPaginatedResponse() {
        UUID id = UUID.randomUUID();
        AlertResponse alert = new AlertResponse(
            id, UUID.randomUUID(), "HIGH", BigDecimal.valueOf(0.75),
            "OPEN", BigDecimal.valueOf(500), "MCH001", "USR001", 250, null, Instant.now()
        );
        PagedResponse<AlertResponse> paged = new PagedResponse<>(List.of(alert), 1, 1, 0, 20);
        when(alertService.getAlerts(any(), any(), eq(0), eq(20))).thenReturn(paged);

        ResponseEntity<PagedResponse<AlertResponse>> result = alertController.getAlerts(null, null, 0, 20);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().totalElements()).isEqualTo(1);
        assertThat(result.getBody().content()).hasSize(1);
        assertThat(result.getBody().content().get(0).riskLevel()).isEqualTo("HIGH");
    }

    @Test
    void getAlertDetailReturnsFullInfo() {
        UUID id = UUID.randomUUID();
        AlertDetailResponse detail = new AlertDetailResponse(
            id, "CRITICAL", BigDecimal.valueOf(0.92), BigDecimal.valueOf(0.88),
            "OPEN", List.of("AMOUNT_EXCEEDS_THRESHOLD"), Map.of("amount_zscore", 5.2),
            "High risk transaction", 80, null, null, Instant.now(),
            new AlertDetailResponse.TransactionInfo("TXN001", "USR001", "MCH001",
                BigDecimal.valueOf(5000), "USD", "USA", "New York", "online", "credit", false, Instant.now())
        );
        when(alertService.getAlertDetail(id)).thenReturn(detail);

        ResponseEntity<AlertDetailResponse> result = alertController.getAlertDetail(id);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().riskLevel()).isEqualTo("CRITICAL");
        assertThat(result.getBody().contextSummary()).isNotEmpty();
        assertThat(result.getBody().ruleFlags()).contains("AMOUNT_EXCEEDS_THRESHOLD");
    }

    @Test
    void updateStatusCallsService() {
        UUID id = UUID.randomUUID();
        alertController.updateStatus(id, Map.of("status", "INVESTIGATING"));
        verify(alertService).updateStatus(id, "INVESTIGATING");
    }

    @Test
    void getAlertStatsReturnsCounts() {
        when(alertService.getAlertStats()).thenReturn(Map.of("total", 10L, "open", 5L, "critical", 2L));

        ResponseEntity<Map<String, Long>> result = alertController.getStats();
        assertThat(result.getBody()).containsEntry("total", 10L);
        assertThat(result.getBody()).containsEntry("critical", 2L);
    }

    @Test
    void getAlertDetailNotFoundThrows() {
        UUID id = UUID.randomUUID();
        when(alertService.getAlertDetail(id)).thenThrow(new ResourceNotFoundException("Not found"));

        assertThatThrownBy(() -> alertController.getAlertDetail(id))
            .isInstanceOf(ResourceNotFoundException.class);
    }
}

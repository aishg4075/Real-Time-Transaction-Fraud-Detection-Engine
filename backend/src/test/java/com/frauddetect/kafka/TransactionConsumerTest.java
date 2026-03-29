package com.frauddetect.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.frauddetect.dto.TransactionEvent;
import com.frauddetect.model.FraudAlert;
import com.frauddetect.model.ScoringResult;
import com.frauddetect.model.Transaction;
import com.frauddetect.repository.AlertRepository;
import com.frauddetect.repository.TransactionRepository;
import com.frauddetect.scoring.ScoringPipeline;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionConsumerTest {

    @Mock private TransactionRepository txnRepo;
    @Mock private AlertRepository alertRepo;
    @Mock private ScoringPipeline scoringPipeline;
    @Mock private ApplicationEventPublisher eventPublisher;

    private TransactionConsumer consumer;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        consumer = new TransactionConsumer(txnRepo, alertRepo, scoringPipeline, eventPublisher, objectMapper);
        ReflectionTestUtils.setField(consumer, "alertThreshold", 0.25);
    }

    @Test
    void consumeSavesTransaction() {
        TransactionEvent event = createEvent();
        Transaction saved = new Transaction(UUID.randomUUID(), event.transactionId(), event.userRef(),
            event.merchantId(), event.amount(), "USD", "USA", "New York", null, null,
            "online", "credit", false, event.timestamp(), Instant.now());

        when(txnRepo.save(any())).thenReturn(saved);
        when(scoringPipeline.score(any())).thenReturn(lowRiskResult());

        consumer.consume(event);

        verify(txnRepo).save(any());
    }

    @Test
    void consumeRunsScoringPipeline() {
        TransactionEvent event = createEvent();
        Transaction saved = new Transaction(UUID.randomUUID(), event.transactionId(), event.userRef(),
            event.merchantId(), event.amount(), "USD", "USA", "New York", null, null,
            "online", "credit", false, event.timestamp(), Instant.now());

        when(txnRepo.save(any())).thenReturn(saved);
        when(scoringPipeline.score(any())).thenReturn(lowRiskResult());

        consumer.consume(event);

        verify(scoringPipeline).score(any());
    }

    @Test
    void consumeDoesNotCreateAlertForLowScore() {
        TransactionEvent event = createEvent();
        Transaction saved = new Transaction(UUID.randomUUID(), event.transactionId(), event.userRef(),
            event.merchantId(), event.amount(), "USD", "USA", "New York", null, null,
            "online", "credit", false, event.timestamp(), Instant.now());

        when(txnRepo.save(any())).thenReturn(saved);
        when(scoringPipeline.score(any())).thenReturn(lowRiskResult());

        consumer.consume(event);

        verify(alertRepo, never()).save(any());
    }

    @Test
    void consumeHandlesExceptionsGracefully() {
        TransactionEvent event = createEvent();
        when(txnRepo.save(any())).thenThrow(new RuntimeException("DB error"));

        // Should not throw - just log the error
        consumer.consume(event);
    }

    private TransactionEvent createEvent() {
        return new TransactionEvent(
            "TXN-TEST-001", "USR00001", "MCH001",
            BigDecimal.valueOf(50.00), "USD", "USA", "New York",
            40.7128, -74.006, "online", "credit", false, Instant.now()
        );
    }

    private ScoringResult lowRiskResult() {
        return new ScoringResult(0.05, 0.0, 0.03, "LOW", List.of(), "Low risk", Map.of());
    }
}

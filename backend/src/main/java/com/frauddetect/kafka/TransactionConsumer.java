package com.frauddetect.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.frauddetect.dto.TransactionEvent;
import com.frauddetect.model.FraudAlert;
import com.frauddetect.model.ScoringResult;
import com.frauddetect.model.Transaction;
import com.frauddetect.repository.AlertRepository;
import com.frauddetect.repository.TransactionRepository;
import com.frauddetect.scoring.ScoringPipeline;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
public class TransactionConsumer {

    private static final Logger log = LoggerFactory.getLogger(TransactionConsumer.class);

    private final TransactionRepository txnRepo;
    private final AlertRepository alertRepo;
    private final ScoringPipeline scoringPipeline;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    @Value("${fraud.scoring.alert-threshold:0.25}")
    private double alertThreshold;

    public TransactionConsumer(TransactionRepository txnRepo, AlertRepository alertRepo,
                               ScoringPipeline scoringPipeline, ApplicationEventPublisher eventPublisher,
                               ObjectMapper objectMapper) {
        this.txnRepo = txnRepo;
        this.alertRepo = alertRepo;
        this.scoringPipeline = scoringPipeline;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${fraud.kafka.topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(TransactionEvent event) {
        long startTime = System.currentTimeMillis();

        try {
            // 1. Save transaction to DB
            Transaction txn = new Transaction(
                null, event.transactionId(), event.userRef(), event.merchantId(),
                event.amount(), event.currency(), event.country(), event.city(),
                event.latitude() != null ? BigDecimal.valueOf(event.latitude()) : null,
                event.longitude() != null ? BigDecimal.valueOf(event.longitude()) : null,
                event.channel(), event.cardType(), event.isInternational(),
                event.timestamp() != null ? event.timestamp() : Instant.now(), null
            );
            txn = txnRepo.save(txn);

            // 2. Score transaction
            ScoringResult result = scoringPipeline.score(txn);

            // 3. Create alert if score exceeds threshold
            if (result.combinedScore() > alertThreshold) {
                String featureJson = objectMapper.writeValueAsString(result.featureSummary());
                String ruleFlags = String.join(",", result.triggeredRules());

                FraudAlert alert = new FraudAlert(
                    null, txn.id(), result.riskLevel(),
                    BigDecimal.valueOf(result.combinedScore()),
                    BigDecimal.valueOf(result.mlScore()),
                    ruleFlags, featureJson, result.contextSummary(),
                    "OPEN", null, null, null,
                    computePriorityRank(result.combinedScore()), null, null
                );
                alert = alertRepo.save(alert);

                // 4. Publish event for SSE
                eventPublisher.publishEvent(new AlertCreatedEvent(this, alert, txn));

                log.info("Alert created: txn={} risk={} score={:.4f}",
                    event.transactionId(), result.riskLevel(), result.combinedScore());
            }

            long elapsed = System.currentTimeMillis() - startTime;
            log.debug("Processed txn={} in {}ms mlScore={:.4f} ruleScore={:.4f} combined={:.4f}",
                event.transactionId(), elapsed, result.mlScore(), result.ruleScore(), result.combinedScore());

        } catch (Exception e) {
            log.error("Failed to process transaction: {}", event.transactionId(), e);
        }
    }

    private int computePriorityRank(double score) {
        // Lower rank = higher priority. 1 = most urgent.
        return (int) ((1.0 - score) * 1000);
    }

    public record AlertCreatedEvent(Object source, FraudAlert alert, Transaction transaction) {
        public AlertCreatedEvent {
            if (source == null) throw new NullPointerException();
        }
    }
}

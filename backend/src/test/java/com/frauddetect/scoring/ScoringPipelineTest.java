package com.frauddetect.scoring;

import com.frauddetect.feature.FeatureExtractor;
import com.frauddetect.model.ScoringResult;
import com.frauddetect.model.Transaction;
import com.frauddetect.model.TransactionFeatures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScoringPipelineTest {

    @Mock
    private FeatureExtractor featureExtractor;

    @Mock
    private RuleEngine ruleEngine;

    @Mock
    private OnnxModelScorer onnxModelScorer;

    private ScoringPipeline scoringPipeline;

    @BeforeEach
    void setUp() {
        scoringPipeline = new ScoringPipeline(featureExtractor, ruleEngine, onnxModelScorer);
        ReflectionTestUtils.setField(scoringPipeline, "mlWeight", 0.6);
        ReflectionTestUtils.setField(scoringPipeline, "ruleWeight", 0.4);
        ReflectionTestUtils.setField(scoringPipeline, "alertThreshold", 0.25);
    }

    private Transaction createTransaction() {
        return new Transaction(
                null, "TXN001", "USR001", "MCH001", BigDecimal.valueOf(100), "USD",
                "USA", "New York", BigDecimal.valueOf(40.7128), BigDecimal.valueOf(-74.0060),
                "online", "credit", false, Instant.now(), null
        );
    }

    @Test
    @DisplayName("Full pipeline produces a valid ScoringResult")
    void fullPipelineProducesScoringResult() {
        Transaction txn = createTransaction();
        TransactionFeatures features = new TransactionFeatures();
        features.set("hour_of_day", 14);
        features.set("amount_vs_median", 1.5);

        when(featureExtractor.extract(any(Transaction.class))).thenReturn(features);
        when(ruleEngine.evaluate(any(Transaction.class), any(TransactionFeatures.class)))
                .thenReturn(new RuleEngine.RuleResult(0.25, List.of("AMOUNT_EXCEEDS_THRESHOLD")));
        when(onnxModelScorer.score(any(double[].class))).thenReturn(0.7);

        ScoringResult result = scoringPipeline.score(txn);

        assertNotNull(result);
        assertEquals(0.7, result.mlScore(), 0.001);
        assertEquals(0.25, result.ruleScore(), 0.001);
        // combined = 0.6 * 0.7 + 0.4 * 0.25 = 0.42 + 0.10 = 0.52
        assertEquals(0.52, result.combinedScore(), 0.01);
        assertNotNull(result.riskLevel());
        assertNotNull(result.triggeredRules());
        assertNotNull(result.featureSummary());
    }

    @Test
    @DisplayName("Context summary is never null or empty")
    void contextSummaryNeverEmpty() {
        Transaction txn = createTransaction();
        TransactionFeatures features = new TransactionFeatures();

        when(featureExtractor.extract(any(Transaction.class))).thenReturn(features);
        when(ruleEngine.evaluate(any(Transaction.class), any(TransactionFeatures.class)))
                .thenReturn(new RuleEngine.RuleResult(0.0, List.of()));
        when(onnxModelScorer.score(any(double[].class))).thenReturn(0.1);

        ScoringResult result = scoringPipeline.score(txn);

        assertNotNull(result.contextSummary());
        assertFalse(result.contextSummary().isEmpty(), "Context summary should not be empty");
    }

    @Test
    @DisplayName("Risk level assignment matches score thresholds")
    void riskLevelMatchesScoreThresholds() {
        Transaction txn = createTransaction();
        TransactionFeatures features = new TransactionFeatures();

        when(featureExtractor.extract(any(Transaction.class))).thenReturn(features);

        // Test LOW risk: combined < 0.3
        when(ruleEngine.evaluate(any(Transaction.class), any(TransactionFeatures.class)))
                .thenReturn(new RuleEngine.RuleResult(0.0, List.of()));
        when(onnxModelScorer.score(any(double[].class))).thenReturn(0.1);
        ScoringResult lowResult = scoringPipeline.score(txn);
        assertEquals("LOW", lowResult.riskLevel());

        // Test MEDIUM risk: 0.3 <= combined < 0.6
        when(ruleEngine.evaluate(any(Transaction.class), any(TransactionFeatures.class)))
                .thenReturn(new RuleEngine.RuleResult(0.5, List.of("AMOUNT_EXCEEDS_THRESHOLD")));
        when(onnxModelScorer.score(any(double[].class))).thenReturn(0.4);
        ScoringResult medResult = scoringPipeline.score(txn);
        // combined = 0.6*0.4 + 0.4*0.5 = 0.24 + 0.20 = 0.44
        assertEquals("MEDIUM", medResult.riskLevel());

        // Test HIGH risk: 0.6 <= combined < 0.85
        when(ruleEngine.evaluate(any(Transaction.class), any(TransactionFeatures.class)))
                .thenReturn(new RuleEngine.RuleResult(0.8, List.of("AMOUNT_EXCEEDS_THRESHOLD", "IMPOSSIBLE_TRAVEL")));
        when(onnxModelScorer.score(any(double[].class))).thenReturn(0.7);
        ScoringResult highResult = scoringPipeline.score(txn);
        // combined = 0.6*0.7 + 0.4*0.8 = 0.42 + 0.32 = 0.74
        assertEquals("HIGH", highResult.riskLevel());

        // Test CRITICAL risk: combined >= 0.85
        when(ruleEngine.evaluate(any(Transaction.class), any(TransactionFeatures.class)))
                .thenReturn(new RuleEngine.RuleResult(1.0, List.of("AMOUNT_EXCEEDS_THRESHOLD", "IMPOSSIBLE_TRAVEL", "VELOCITY_SPIKE")));
        when(onnxModelScorer.score(any(double[].class))).thenReturn(0.95);
        ScoringResult criticalResult = scoringPipeline.score(txn);
        // combined = 0.6*0.95 + 0.4*1.0 = 0.57 + 0.40 = 0.97
        assertEquals("CRITICAL", criticalResult.riskLevel());
    }
}

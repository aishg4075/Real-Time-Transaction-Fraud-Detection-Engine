package com.frauddetect.scoring;

import com.frauddetect.model.Transaction;
import com.frauddetect.model.TransactionFeatures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RuleEngineTest {

    private RuleEngine ruleEngine;

    @BeforeEach
    void setUp() {
        ruleEngine = new RuleEngine();
        // Set the @Value fields manually since we are not using Spring context
        ReflectionTestUtils.setField(ruleEngine, "highAmountThreshold", 5000.00);
        ReflectionTestUtils.setField(ruleEngine, "velocityMaxPerHour", 10);
        ReflectionTestUtils.setField(ruleEngine, "highRiskCountries", List.of("NGA", "BRA", "RUS", "UKR"));
        ReflectionTestUtils.setField(ruleEngine, "highRiskCategories", List.of("crypto_exchange", "gambling", "wire_transfer"));
    }

    private Transaction createTransaction(BigDecimal amount, String country) {
        return new Transaction(
                null, "TXN001", "USR001", "MCH001", amount, "USD", country, "City",
                BigDecimal.valueOf(40.7128), BigDecimal.valueOf(-74.0060),
                "online", "credit", false, Instant.now(), null
        );
    }

    @Test
    @DisplayName("AMOUNT_EXCEEDS_THRESHOLD triggers for amounts > 5000")
    void amountExceedsThresholdRule() {
        Transaction txn = createTransaction(BigDecimal.valueOf(6000), "USA");
        TransactionFeatures features = new TransactionFeatures();

        RuleEngine.RuleResult result = ruleEngine.evaluate(txn, features);

        assertTrue(result.triggeredRules().contains("AMOUNT_EXCEEDS_THRESHOLD"));
        assertTrue(result.ruleScore() > 0);
    }

    @Test
    @DisplayName("VELOCITY_SPIKE triggers when txn_count_last_1h > 10")
    void velocitySpikeRule() {
        Transaction txn = createTransaction(BigDecimal.valueOf(100), "USA");
        TransactionFeatures features = new TransactionFeatures();
        features.set("txn_count_last_1h", 15);

        RuleEngine.RuleResult result = ruleEngine.evaluate(txn, features);

        assertTrue(result.triggeredRules().contains("VELOCITY_SPIKE"));
    }

    @Test
    @DisplayName("IMPOSSIBLE_TRAVEL triggers when impossible_travel feature is 1.0")
    void impossibleTravelRule() {
        Transaction txn = createTransaction(BigDecimal.valueOf(100), "USA");
        TransactionFeatures features = new TransactionFeatures();
        features.set("impossible_travel", 1.0);

        RuleEngine.RuleResult result = ruleEngine.evaluate(txn, features);

        assertTrue(result.triggeredRules().contains("IMPOSSIBLE_TRAVEL"));
        // Weight for impossible travel is 0.40
        assertTrue(result.ruleScore() >= 0.40);
    }

    @Test
    @DisplayName("No rules triggered for a clean, low-value domestic transaction")
    void noRulesTriggeredForCleanTransaction() {
        Transaction txn = createTransaction(BigDecimal.valueOf(50), "USA");
        TransactionFeatures features = new TransactionFeatures();
        // Set features that would NOT trigger any rules
        features.set("txn_count_last_1h", 2);
        features.set("impossible_travel", 0.0);
        features.set("is_night", 0.0);
        features.set("amount_vs_median", 1.0);
        features.set("new_merchant", 0.0);
        features.set("is_high_value", 0.0);
        features.set("minutes_since_last_txn", 30);
        features.set("is_first_txn", 0.0);
        features.set("is_international", 0.0);
        features.set("new_country", 0.0);
        features.set("amount_zscore", 0.5);
        features.set("merchant_category_risk", 0.05);

        RuleEngine.RuleResult result = ruleEngine.evaluate(txn, features);

        assertTrue(result.triggeredRules().isEmpty(), "No rules should trigger for clean transaction");
        assertEquals(0.0, result.ruleScore(), 0.001);
    }

    @Test
    @DisplayName("Multiple rules can trigger simultaneously")
    void multipleRulesTriggered() {
        // High amount + high risk country + impossible travel
        Transaction txn = createTransaction(BigDecimal.valueOf(10000), "NGA");
        TransactionFeatures features = new TransactionFeatures();
        features.set("impossible_travel", 1.0);
        features.set("txn_count_last_1h", 15);
        features.set("amount_zscore", 5.0);

        RuleEngine.RuleResult result = ruleEngine.evaluate(txn, features);

        assertTrue(result.triggeredRules().contains("AMOUNT_EXCEEDS_THRESHOLD"));
        assertTrue(result.triggeredRules().contains("HIGH_RISK_COUNTRY"));
        assertTrue(result.triggeredRules().contains("IMPOSSIBLE_TRAVEL"));
        assertTrue(result.triggeredRules().contains("VELOCITY_SPIKE"));
        assertTrue(result.triggeredRules().contains("AMOUNT_ANOMALY"));
        assertTrue(result.triggeredRules().size() >= 5);
        // Score is capped at 1.0
        assertTrue(result.ruleScore() <= 1.0);
    }
}

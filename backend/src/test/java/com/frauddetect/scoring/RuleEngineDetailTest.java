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

/**
 * Detailed individual rule tests for RuleEngine.
 * Each test isolates a single rule by setting only the features/values needed to trigger it.
 */
class RuleEngineDetailTest {

    private RuleEngine ruleEngine;

    @BeforeEach
    void setUp() {
        ruleEngine = new RuleEngine();
        ReflectionTestUtils.setField(ruleEngine, "highAmountThreshold", 5000.00);
        ReflectionTestUtils.setField(ruleEngine, "velocityMaxPerHour", 10);
        ReflectionTestUtils.setField(ruleEngine, "highRiskCountries", List.of("NGA", "BRA", "RUS", "UKR"));
        ReflectionTestUtils.setField(ruleEngine, "highRiskCategories", List.of("crypto_exchange", "gambling", "wire_transfer"));
    }

    /**
     * Helper to create a Transaction with the given amount and country.
     * All other fields use safe defaults that should not trigger any rules.
     */
    private Transaction createTransaction(BigDecimal amount, String country) {
        return new Transaction(
                null, "TXN1", "USR1", "MCH001", amount, "USD", country, "NY",
                BigDecimal.valueOf(40.7), BigDecimal.valueOf(-74.0),
                "online", "credit", false, Instant.now(), null
        );
    }

    /**
     * Returns a TransactionFeatures instance with all features set to safe (non-triggering) defaults.
     */
    private TransactionFeatures safeFeatures() {
        TransactionFeatures features = new TransactionFeatures();
        features.set("txn_count_last_1h", 1);
        features.set("impossible_travel", 0.0);
        features.set("merchant_category_risk", 0.1);
        features.set("is_night", 0.0);
        features.set("amount_vs_median", 1.0);
        features.set("new_merchant", 0.0);
        features.set("is_high_value", 0.0);
        features.set("minutes_since_last_txn", 60);
        features.set("is_first_txn", 0.0);
        features.set("is_international", 0.0);
        features.set("new_country", 0.0);
        features.set("amount_zscore", 0.5);
        return features;
    }

    @Test
    @DisplayName("Rule 1: AMOUNT_EXCEEDS_THRESHOLD triggers when amount > 5000")
    void testAmountExceedsThreshold() {
        Transaction txn = createTransaction(BigDecimal.valueOf(7500), "USA");
        TransactionFeatures features = safeFeatures();

        RuleEngine.RuleResult result = ruleEngine.evaluate(txn, features);

        assertTrue(result.triggeredRules().contains("AMOUNT_EXCEEDS_THRESHOLD"),
                "AMOUNT_EXCEEDS_THRESHOLD should be triggered for amount 7500");
        assertTrue(result.ruleScore() > 0, "Score should be positive when a rule triggers");
        // Weight is 0.25
        assertEquals(0.25, result.ruleScore(), 0.001);
    }

    @Test
    @DisplayName("Rule 2: VELOCITY_SPIKE triggers when txn_count_last_1h > 10")
    void testVelocitySpike() {
        Transaction txn = createTransaction(BigDecimal.valueOf(100), "USA");
        TransactionFeatures features = safeFeatures();
        features.set("txn_count_last_1h", 15);

        RuleEngine.RuleResult result = ruleEngine.evaluate(txn, features);

        assertTrue(result.triggeredRules().contains("VELOCITY_SPIKE"),
                "VELOCITY_SPIKE should be triggered when txn_count_last_1h=15 exceeds threshold of 10");
        assertTrue(result.ruleScore() > 0, "Score should be positive");
        // Weight is 0.30
        assertEquals(0.30, result.ruleScore(), 0.001);
    }

    @Test
    @DisplayName("Rule 3: IMPOSSIBLE_TRAVEL triggers when impossible_travel=1.0")
    void testImpossibleTravel() {
        Transaction txn = createTransaction(BigDecimal.valueOf(100), "USA");
        TransactionFeatures features = safeFeatures();
        features.set("impossible_travel", 1.0);

        RuleEngine.RuleResult result = ruleEngine.evaluate(txn, features);

        assertTrue(result.triggeredRules().contains("IMPOSSIBLE_TRAVEL"),
                "IMPOSSIBLE_TRAVEL should be triggered when impossible_travel feature is 1.0");
        assertTrue(result.ruleScore() > 0, "Score should be positive");
        // Weight is 0.40
        assertEquals(0.40, result.ruleScore(), 0.001);
    }

    @Test
    @DisplayName("Rule 4: HIGH_RISK_COUNTRY triggers for NGA country code")
    void testHighRiskCountry() {
        Transaction txn = createTransaction(BigDecimal.valueOf(100), "NGA");
        TransactionFeatures features = safeFeatures();

        RuleEngine.RuleResult result = ruleEngine.evaluate(txn, features);

        assertTrue(result.triggeredRules().contains("HIGH_RISK_COUNTRY"),
                "HIGH_RISK_COUNTRY should be triggered for NGA");
        assertTrue(result.ruleScore() > 0, "Score should be positive");
        // Weight is 0.20
        assertEquals(0.20, result.ruleScore(), 0.001);
    }

    @Test
    @DisplayName("Rule 5: HIGH_RISK_CATEGORY triggers when merchant_category_risk >= 0.8")
    void testHighRiskCategory() {
        Transaction txn = createTransaction(BigDecimal.valueOf(100), "USA");
        TransactionFeatures features = safeFeatures();
        // merchant_category_risk >= 0.8 triggers HIGH_RISK_CATEGORY
        features.set("merchant_category_risk", 0.9);

        RuleEngine.RuleResult result = ruleEngine.evaluate(txn, features);

        assertTrue(result.triggeredRules().contains("HIGH_RISK_CATEGORY"),
                "HIGH_RISK_CATEGORY should be triggered when merchant_category_risk=0.9 (>= 0.8)");
        assertTrue(result.ruleScore() > 0, "Score should be positive");
        // Weight is 0.20
        assertEquals(0.20, result.ruleScore(), 0.001);
    }

    @Test
    @DisplayName("Rule 6: NIGHT_TRANSACTION triggers when is_night=1 and amount_vs_median > 2")
    void testNightTransaction() {
        Transaction txn = createTransaction(BigDecimal.valueOf(100), "USA");
        TransactionFeatures features = safeFeatures();
        features.set("is_night", 1.0);
        features.set("amount_vs_median", 3.5);

        RuleEngine.RuleResult result = ruleEngine.evaluate(txn, features);

        assertTrue(result.triggeredRules().contains("NIGHT_TRANSACTION"),
                "NIGHT_TRANSACTION should trigger when is_night=1 and amount_vs_median=3.5");
        assertTrue(result.ruleScore() > 0, "Score should be positive");
        // Weight is 0.15
        assertEquals(0.15, result.ruleScore(), 0.001);
    }

    @Test
    @DisplayName("Rule 8: RAPID_SUCCESSION triggers when minutes_since_last_txn < 2 and not first txn")
    void testRapidSuccession() {
        Transaction txn = createTransaction(BigDecimal.valueOf(100), "USA");
        TransactionFeatures features = safeFeatures();
        features.set("minutes_since_last_txn", 0.5);
        features.set("is_first_txn", 0.0);

        RuleEngine.RuleResult result = ruleEngine.evaluate(txn, features);

        assertTrue(result.triggeredRules().contains("RAPID_SUCCESSION"),
                "RAPID_SUCCESSION should trigger when minutes_since_last_txn=0.5 (< 2) and is_first_txn=0");
        assertTrue(result.ruleScore() > 0, "Score should be positive");
        // Weight is 0.25
        assertEquals(0.25, result.ruleScore(), 0.001);
    }

    @Test
    @DisplayName("No rules trigger for a clean domestic low-value transaction with safe features")
    void testNoRulesTriggeredCleanTransaction() {
        Transaction txn = createTransaction(BigDecimal.valueOf(50), "USA");
        TransactionFeatures features = safeFeatures();

        RuleEngine.RuleResult result = ruleEngine.evaluate(txn, features);

        assertTrue(result.triggeredRules().isEmpty(),
                "No rules should trigger for a clean transaction, but triggered: " + result.triggeredRules());
        assertEquals(0.0, result.ruleScore(), 0.001,
                "Score should be 0.0 for a clean transaction with no triggered rules");
    }
}

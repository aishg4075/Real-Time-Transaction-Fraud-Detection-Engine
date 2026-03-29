package com.frauddetect.feature;

import com.frauddetect.model.Transaction;
import com.frauddetect.model.TransactionFeatures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BehavioralFeaturesTest {

    private Transaction createTransaction(String txnId, String merchantId, BigDecimal amount,
                                           String channel, Instant timestamp) {
        return new Transaction(
                null, txnId, "USR001", merchantId, amount, "USD", "USA", "New York",
                BigDecimal.valueOf(40.7128), BigDecimal.valueOf(-74.0060),
                channel, "credit", false, timestamp, null
        );
    }

    @Test
    @DisplayName("amount_zscore is calculated correctly from user stats")
    void amountZscoreCalculation() {
        Instant now = Instant.now();
        Transaction txn = createTransaction("TXN001", "MCH001", BigDecimal.valueOf(500),
                "online", now);

        // User stats: mean=100, std=50
        Map<String, Double> userStats = Map.of(
                "mean", 100.0,
                "std", 50.0,
                "median", 90.0,
                "max", 200.0
        );

        TransactionFeatures features = new TransactionFeatures();
        new BehavioralFeatures(userStats, List.of()).extract(txn, features);

        // zscore = (500 - 100) / 50 = 8.0
        assertEquals(8.0, features.get("amount_zscore"), 0.001);
    }

    @Test
    @DisplayName("is_high_value is 1.0 for amounts >= 5000")
    void isHighValueFlag() {
        Instant now = Instant.now();
        Transaction highTxn = createTransaction("TXN002", "MCH001", BigDecimal.valueOf(5000),
                "online", now);
        Transaction lowTxn = createTransaction("TXN003", "MCH001", BigDecimal.valueOf(4999),
                "online", now);

        Map<String, Double> userStats = Map.of("mean", 100.0, "std", 50.0, "median", 90.0, "max", 200.0);

        TransactionFeatures highFeatures = new TransactionFeatures();
        new BehavioralFeatures(userStats, List.of()).extract(highTxn, highFeatures);

        TransactionFeatures lowFeatures = new TransactionFeatures();
        new BehavioralFeatures(userStats, List.of()).extract(lowTxn, lowFeatures);

        assertEquals(1.0, highFeatures.get("is_high_value"), 0.001);
        assertEquals(0.0, lowFeatures.get("is_high_value"), 0.001);
    }

    @Test
    @DisplayName("new_merchant is 1.0 when merchant not seen in prior history")
    void newMerchantDetection() {
        Instant now = Instant.now();
        Transaction txn = createTransaction("TXN004", "MCH_NEW", BigDecimal.valueOf(100),
                "online", now);

        // History only has MCH001
        List<Transaction> history = List.of(
                createTransaction("H1", "MCH001", BigDecimal.valueOf(50),
                        "online", now.minus(1, ChronoUnit.HOURS)),
                createTransaction("H2", "MCH001", BigDecimal.valueOf(60),
                        "online", now.minus(2, ChronoUnit.HOURS))
        );

        Map<String, Double> userStats = Map.of("mean", 55.0, "std", 5.0, "median", 55.0, "max", 60.0);

        TransactionFeatures features = new TransactionFeatures();
        new BehavioralFeatures(userStats, history).extract(txn, features);

        assertEquals(1.0, features.get("new_merchant"), 0.001);
    }

    @Test
    @DisplayName("velocity_spike is 1.0 when current hour count greatly exceeds average")
    void velocitySpikeDetection() {
        Instant now = Instant.now();
        Transaction txn = createTransaction("TXN005", "MCH001", BigDecimal.valueOf(100),
                "online", now);

        // Build history: many transactions in the last hour but sparse over 7 days
        // We need (count1h + 1) / avgHourlyRate > 3.0
        // If we have 1 transaction per day for 7 days = 7 total over 7*24=168 hours
        // avgHourlyRate = 7/168 = 0.0417
        // We need 10 transactions in last hour: (10 + 1) / 0.0417 = 263 >> 3
        List<Transaction> history = new java.util.ArrayList<>();
        // 10 transactions in the last hour
        for (int i = 1; i <= 10; i++) {
            history.add(createTransaction("R" + i, "MCH001", BigDecimal.valueOf(50),
                    "online", now.minus(i * 5L, ChronoUnit.MINUTES)));
        }
        // 7 transactions spread over the last week (outside last hour)
        for (int i = 1; i <= 7; i++) {
            history.add(createTransaction("D" + i, "MCH001", BigDecimal.valueOf(50),
                    "online", now.minus(i, ChronoUnit.DAYS)));
        }

        Map<String, Double> userStats = Map.of("mean", 50.0, "std", 10.0, "median", 50.0, "max", 50.0);

        TransactionFeatures features = new TransactionFeatures();
        new BehavioralFeatures(userStats, history).extract(txn, features);

        assertEquals(1.0, features.get("velocity_spike"), 0.001);
    }
}

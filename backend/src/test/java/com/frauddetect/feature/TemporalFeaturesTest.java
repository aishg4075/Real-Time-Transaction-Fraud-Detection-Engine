package com.frauddetect.feature;

import com.frauddetect.model.Transaction;
import com.frauddetect.model.TransactionFeatures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TemporalFeaturesTest {

    private Transaction createTransaction(String txnId, BigDecimal amount, Instant timestamp) {
        return new Transaction(
                null, txnId, "USR001", "MCH001", amount, "USD", "USA", "New York",
                BigDecimal.valueOf(40.7128), BigDecimal.valueOf(-74.0060),
                "online", "credit", false, timestamp, null
        );
    }

    @Test
    @DisplayName("hour_of_day is extracted correctly from timestamp")
    void hourOfDayExtraction() {
        // 15:30 UTC
        Instant ts = Instant.parse("2025-06-05T15:30:00Z");
        Transaction txn = createTransaction("TXN001", BigDecimal.valueOf(100), ts);
        TransactionFeatures features = new TransactionFeatures();

        new TemporalFeatures(List.of()).extract(txn, features);

        assertEquals(15.0, features.get("hour_of_day"), 0.001);
    }

    @Test
    @DisplayName("is_weekend is 1.0 for Saturday")
    void isWeekendForSaturday() {
        // 2025-06-07 is a Saturday
        Instant saturday = Instant.parse("2025-06-07T12:00:00Z");
        Transaction txn = createTransaction("TXN002", BigDecimal.valueOf(100), saturday);
        TransactionFeatures features = new TransactionFeatures();

        new TemporalFeatures(List.of()).extract(txn, features);

        assertEquals(1.0, features.get("is_weekend"), 0.001);
    }

    @Test
    @DisplayName("is_night is 1.0 for 2am transaction")
    void isNightFor2am() {
        // 02:00 UTC
        Instant twoAm = Instant.parse("2025-06-05T02:00:00Z");
        Transaction txn = createTransaction("TXN003", BigDecimal.valueOf(100), twoAm);
        TransactionFeatures features = new TransactionFeatures();

        new TemporalFeatures(List.of()).extract(txn, features);

        assertEquals(1.0, features.get("is_night"), 0.001);
    }

    @Test
    @DisplayName("txn_count_last_1h counts transactions within the last hour")
    void txnCountLast1hWithHistory() {
        Instant now = Instant.parse("2025-06-05T12:00:00Z");
        Transaction current = createTransaction("TXN004", BigDecimal.valueOf(100), now);

        // 3 transactions in the last hour, 1 outside the window
        List<Transaction> history = List.of(
                createTransaction("H1", BigDecimal.valueOf(50), now.minus(10, ChronoUnit.MINUTES)),
                createTransaction("H2", BigDecimal.valueOf(60), now.minus(30, ChronoUnit.MINUTES)),
                createTransaction("H3", BigDecimal.valueOf(70), now.minus(55, ChronoUnit.MINUTES)),
                createTransaction("H4", BigDecimal.valueOf(80), now.minus(2, ChronoUnit.HOURS))
        );

        TransactionFeatures features = new TransactionFeatures();
        new TemporalFeatures(history).extract(current, features);

        assertEquals(3.0, features.get("txn_count_last_1h"), 0.001);
    }
}

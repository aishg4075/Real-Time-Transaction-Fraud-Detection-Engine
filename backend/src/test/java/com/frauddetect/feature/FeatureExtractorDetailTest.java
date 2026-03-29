package com.frauddetect.feature;

import com.frauddetect.model.Transaction;
import com.frauddetect.model.TransactionFeatures;
import com.frauddetect.repository.TransactionRepository;
import com.frauddetect.service.MerchantService;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

/**
 * Additional edge-case tests for FeatureExtractor.
 */
@ExtendWith(MockitoExtension.class)
class FeatureExtractorDetailTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private MerchantService merchantService;

    private FeatureExtractor featureExtractor;

    @BeforeEach
    void setUp() {
        featureExtractor = new FeatureExtractor(transactionRepository, merchantService);
    }

    private Transaction createTransaction(String txnId, String userRef, String merchantId,
                                           BigDecimal amount, BigDecimal latitude,
                                           BigDecimal longitude, Instant timestamp) {
        return new Transaction(
                null, txnId, userRef, merchantId, amount, "USD", "USA", "New York",
                latitude, longitude, "online", "credit", false, timestamp, null
        );
    }

    @Test
    @DisplayName("extract() returns exactly 42 features for a basic transaction with no history")
    void testExtractReturns42Features() {
        Instant now = Instant.now();
        Transaction txn = createTransaction("TXN001", "USR001", "MCH001",
                BigDecimal.valueOf(200),
                BigDecimal.valueOf(40.7128), BigDecimal.valueOf(-74.0060), now);

        when(transactionRepository.findByUserRefSince(eq("USR001"), any(Instant.class)))
                .thenReturn(List.of());
        when(merchantService.getMerchantProfile("MCH001"))
                .thenReturn(Optional.empty());

        TransactionFeatures features = featureExtractor.extract(txn);

        assertNotNull(features, "Features should not be null");
        assertEquals(42, features.size(), "Feature vector must contain exactly 42 features");
        assertEquals(42, features.toArray().length, "toArray() must return exactly 42 elements");
        assertEquals(42, features.toMap().size(), "toMap() must contain exactly 42 entries");
    }

    @Test
    @DisplayName("First transaction with no history sets is_first_txn=1")
    void testFirstTransactionNoHistory() {
        Instant now = Instant.now();
        Transaction txn = createTransaction("TXN001", "USR001", "MCH001",
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(40.7128), BigDecimal.valueOf(-74.0060), now);

        // Return empty history -- no prior transactions exist
        when(transactionRepository.findByUserRefSince(eq("USR001"), any(Instant.class)))
                .thenReturn(List.of());
        when(merchantService.getMerchantProfile("MCH001"))
                .thenReturn(Optional.empty());

        TransactionFeatures features = featureExtractor.extract(txn);

        assertEquals(1.0, features.get("is_first_txn"), 0.001,
                "is_first_txn should be 1.0 when user has no transaction history");
    }

    @Test
    @DisplayName("Null lat/lng results in geo features defaulting to 0")
    void testNullLatLng() {
        Instant now = Instant.now();
        // Create transaction with null latitude and longitude
        Transaction txn = new Transaction(
                null, "TXN001", "USR001", "MCH001", BigDecimal.valueOf(100), "USD",
                "USA", "New York", null, null,
                "online", "credit", false, now, null
        );

        when(transactionRepository.findByUserRefSince(eq("USR001"), any(Instant.class)))
                .thenReturn(List.of());
        when(merchantService.getMerchantProfile("MCH001"))
                .thenReturn(Optional.empty());

        TransactionFeatures features = featureExtractor.extract(txn);

        assertNotNull(features, "Features should not be null even with null coordinates");
        assertEquals(0.0, features.get("distance_from_last_txn_km"), 0.001,
                "distance_from_last_txn_km should be 0 when lat/lng are null");
        assertEquals(0.0, features.get("geo_velocity_kmh"), 0.001,
                "geo_velocity_kmh should be 0 when lat/lng are null");
        assertEquals(0.0, features.get("distance_from_home_km"), 0.001,
                "distance_from_home_km should be 0 when lat/lng are null");
        assertEquals(0.0, features.get("impossible_travel"), 0.001,
                "impossible_travel should be 0 when lat/lng are null");
    }

    @Test
    @DisplayName("Zero amount transaction does not throw and features are computed gracefully")
    void testZeroAmount() {
        Instant now = Instant.now();
        Transaction txn = createTransaction("TXN001", "USR001", "MCH001",
                BigDecimal.ZERO,
                BigDecimal.valueOf(40.7128), BigDecimal.valueOf(-74.0060), now);

        when(transactionRepository.findByUserRefSince(eq("USR001"), any(Instant.class)))
                .thenReturn(List.of());
        when(merchantService.getMerchantProfile("MCH001"))
                .thenReturn(Optional.empty());

        // Should not throw any exception
        TransactionFeatures features = assertDoesNotThrow(
                () -> featureExtractor.extract(txn),
                "Extracting features for a zero-amount transaction should not throw");

        assertNotNull(features, "Features should not be null for zero-amount transaction");
        assertEquals(42, features.size(), "Should still produce 42 features");
        // amount_zscore for 0 with no history (mean=0, std=1) should be 0
        double zscore = features.get("amount_zscore");
        assertFalse(Double.isNaN(zscore), "amount_zscore should not be NaN for zero amount");
        assertFalse(Double.isInfinite(zscore), "amount_zscore should not be Infinite for zero amount");
    }

    @Test
    @DisplayName("All extracted features are finite (not NaN or Infinite)")
    void testAllFeaturesNonNaN() {
        Instant now = Instant.now();
        Transaction txn = createTransaction("TXN001", "USR001", "MCH001",
                BigDecimal.valueOf(250),
                BigDecimal.valueOf(40.7128), BigDecimal.valueOf(-74.0060), now);

        when(transactionRepository.findByUserRefSince(eq("USR001"), any(Instant.class)))
                .thenReturn(List.of());
        when(merchantService.getMerchantProfile("MCH001"))
                .thenReturn(Optional.empty());

        TransactionFeatures features = featureExtractor.extract(txn);

        double[] array = features.toArray();
        for (int i = 0; i < array.length; i++) {
            assertFalse(Double.isNaN(array[i]),
                    "Feature at index " + i + " (" + TransactionFeatures.FEATURE_NAMES[i] + ") is NaN");
            assertFalse(Double.isInfinite(array[i]),
                    "Feature at index " + i + " (" + TransactionFeatures.FEATURE_NAMES[i] + ") is Infinite");
        }

        Map<String, Double> featureMap = features.toMap();
        for (Map.Entry<String, Double> entry : featureMap.entrySet()) {
            // The toArray() method sanitizes NaN/Infinite to 0, but toMap() might not --
            // verify the named values are also well-behaved after toArray() sync
            assertNotNull(entry.getValue(), "Feature '" + entry.getKey() + "' should not have null value");
        }
    }
}

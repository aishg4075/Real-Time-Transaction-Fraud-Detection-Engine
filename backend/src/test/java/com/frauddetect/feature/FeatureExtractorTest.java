package com.frauddetect.feature;

import com.frauddetect.model.MerchantProfile;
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
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeatureExtractorTest {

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
                                           BigDecimal amount, Instant timestamp) {
        return new Transaction(
                null, txnId, userRef, merchantId, amount, "USD", "USA", "New York",
                BigDecimal.valueOf(40.7128), BigDecimal.valueOf(-74.0060),
                "online", "credit", false, timestamp, null
        );
    }

    @Test
    @DisplayName("extract() returns TransactionFeatures with 42 features")
    void extractReturns42Features() {
        Instant now = Instant.now();
        Transaction txn = createTransaction("TXN001", "USR001", "MCH001",
                BigDecimal.valueOf(100), now);

        when(transactionRepository.findByUserRefSince(eq("USR001"), any(Instant.class)))
                .thenReturn(List.of());
        when(merchantService.getMerchantProfile("MCH001"))
                .thenReturn(Optional.empty());

        TransactionFeatures features = featureExtractor.extract(txn);

        assertNotNull(features);
        assertEquals(42, features.size());
        double[] array = features.toArray();
        assertEquals(42, array.length);
    }

    @Test
    @DisplayName("extract() populates temporal features correctly (hour, weekend)")
    void extractPopulatesTemporalFeatures() {
        // Saturday at 14:00 UTC
        Instant saturday2pm = Instant.parse("2025-06-07T14:00:00Z");
        Transaction txn = createTransaction("TXN002", "USR001", "MCH001",
                BigDecimal.valueOf(200), saturday2pm);

        when(transactionRepository.findByUserRefSince(eq("USR001"), any(Instant.class)))
                .thenReturn(List.of());
        when(merchantService.getMerchantProfile("MCH001"))
                .thenReturn(Optional.empty());

        TransactionFeatures features = featureExtractor.extract(txn);

        assertEquals(14.0, features.get("hour_of_day"), 0.001);
        assertEquals(1.0, features.get("is_weekend"), 0.001);
    }

    @Test
    @DisplayName("extract() computes behavioral features (amount z-score) with history")
    void extractComputesBehavioralFeatures() {
        Instant now = Instant.now();
        Transaction txn = createTransaction("TXN003", "USR001", "MCH001",
                BigDecimal.valueOf(5000), now);

        // Build history: 5 transactions averaging $100
        List<Transaction> history = List.of(
                createTransaction("H1", "USR001", "MCH001", BigDecimal.valueOf(80), now.minus(1, ChronoUnit.HOURS)),
                createTransaction("H2", "USR001", "MCH001", BigDecimal.valueOf(100), now.minus(2, ChronoUnit.HOURS)),
                createTransaction("H3", "USR001", "MCH001", BigDecimal.valueOf(120), now.minus(3, ChronoUnit.HOURS)),
                createTransaction("H4", "USR001", "MCH001", BigDecimal.valueOf(90), now.minus(1, ChronoUnit.DAYS)),
                createTransaction("H5", "USR001", "MCH001", BigDecimal.valueOf(110), now.minus(2, ChronoUnit.DAYS))
        );

        when(transactionRepository.findByUserRefSince(eq("USR001"), any(Instant.class)))
                .thenReturn(history);
        when(merchantService.getMerchantProfile("MCH001"))
                .thenReturn(Optional.empty());

        TransactionFeatures features = featureExtractor.extract(txn);

        // Amount of 5000 with mean ~100 should yield a large z-score
        double zscore = features.get("amount_zscore");
        assertTrue(zscore > 3.0, "Z-score for $5000 against ~$100 avg should be > 3, was " + zscore);
    }

    @Test
    @DisplayName("extract() computes geo features (distance calculation) with prior location")
    void extractComputesGeoFeatures() {
        Instant now = Instant.now();
        // Current transaction in New York
        Transaction txn = createTransaction("TXN004", "USR001", "MCH001",
                BigDecimal.valueOf(100), now);

        // Prior transaction in Los Angeles (LAX approx coords)
        Transaction priorTxn = new Transaction(
                null, "H1", "USR001", "MCH001", BigDecimal.valueOf(50), "USD", "USA", "Los Angeles",
                BigDecimal.valueOf(33.9425), BigDecimal.valueOf(-118.4081),
                "online", "credit", false, now.minus(1, ChronoUnit.HOURS), null
        );

        when(transactionRepository.findByUserRefSince(eq("USR001"), any(Instant.class)))
                .thenReturn(List.of(priorTxn));
        when(merchantService.getMerchantProfile("MCH001"))
                .thenReturn(Optional.empty());

        TransactionFeatures features = featureExtractor.extract(txn);

        // NY to LA is roughly 3,944 km
        double distance = features.get("distance_from_last_txn_km");
        assertTrue(distance > 3500, "Distance NY->LA should be > 3500 km, was " + distance);
        assertTrue(distance < 4500, "Distance NY->LA should be < 4500 km, was " + distance);
    }

    @Test
    @DisplayName("extract() uses MerchantService to populate merchant features")
    void extractUsesMerchantService() {
        Instant now = Instant.now();
        Transaction txn = createTransaction("TXN005", "USR001", "MCH001",
                BigDecimal.valueOf(300), now);

        MerchantProfile profile = new MerchantProfile(
                UUID.randomUUID(), "MCH001", "Test Merchant", "electronics",
                "USA", "New York", BigDecimal.valueOf(150.0), 10000L,
                BigDecimal.valueOf(0.05), Instant.now().minus(365, ChronoUnit.DAYS), Instant.now()
        );

        when(transactionRepository.findByUserRefSince(eq("USR001"), any(Instant.class)))
                .thenReturn(List.of());
        when(merchantService.getMerchantProfile("MCH001"))
                .thenReturn(Optional.of(profile));

        TransactionFeatures features = featureExtractor.extract(txn);

        assertEquals(0.05, features.get("merchant_fraud_rate"), 0.001);
        assertEquals(150.0, features.get("merchant_avg_txn"), 0.001);
        // amount 300 / avg 150 = 2.0
        assertEquals(2.0, features.get("amount_vs_merchant_avg"), 0.001);
    }
}

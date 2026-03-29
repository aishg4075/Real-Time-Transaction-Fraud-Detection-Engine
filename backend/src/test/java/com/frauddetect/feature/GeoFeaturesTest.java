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

class GeoFeaturesTest {

    private Transaction createTransaction(String txnId, BigDecimal lat, BigDecimal lng,
                                           String country, Instant timestamp) {
        return new Transaction(
                null, txnId, "USR001", "MCH001", BigDecimal.valueOf(100), "USD",
                country, "City", lat, lng,
                "online", "credit", false, timestamp, null
        );
    }

    @Test
    @DisplayName("haversine distance calculation returns known distances within tolerance")
    void haversineDistanceCalculation() {
        // New York (40.7128, -74.0060) to London (51.5074, -0.1278)
        // Known distance: approximately 5,570 km
        double distance = GeoFeatures.haversine(40.7128, -74.0060, 51.5074, -0.1278);

        assertTrue(distance > 5500, "NY to London should be > 5500 km, was " + distance);
        assertTrue(distance < 5700, "NY to London should be < 5700 km, was " + distance);

        // Same point should return 0
        double zero = GeoFeatures.haversine(40.7128, -74.0060, 40.7128, -74.0060);
        assertEquals(0.0, zero, 0.01);

        // New York to Los Angeles (~3944 km)
        double nyToLa = GeoFeatures.haversine(40.7128, -74.0060, 33.9425, -118.4081);
        assertTrue(nyToLa > 3900, "NY to LA should be > 3900 km, was " + nyToLa);
        assertTrue(nyToLa < 4000, "NY to LA should be < 4000 km, was " + nyToLa);
    }

    @Test
    @DisplayName("impossible_travel is 1.0 when geo velocity exceeds 900 km/h")
    void impossibleTravelDetection() {
        Instant now = Instant.now();

        // Prior transaction in New York, 30 minutes ago
        Transaction priorTxn = createTransaction("H1",
                BigDecimal.valueOf(40.7128), BigDecimal.valueOf(-74.0060),
                "USA", now.minus(30, ChronoUnit.MINUTES));

        // Current transaction in London (5570 km away, 30 min = impossible)
        // velocity = 5570 / 0.5 = 11140 km/h >> 900
        Transaction txn = createTransaction("TXN001",
                BigDecimal.valueOf(51.5074), BigDecimal.valueOf(-0.1278),
                "GBR", now);

        TransactionFeatures features = new TransactionFeatures();
        new GeoFeatures(List.of(priorTxn)).extract(txn, features);

        assertEquals(1.0, features.get("impossible_travel"), 0.001);
        assertTrue(features.get("geo_velocity_kmh") > 900,
                "Geo velocity should exceed 900 km/h");
    }

    @Test
    @DisplayName("new_country is 1.0 when country not seen in history")
    void newCountryFlag() {
        Instant now = Instant.now();

        // History is all in USA
        List<Transaction> history = List.of(
                createTransaction("H1",
                        BigDecimal.valueOf(40.7128), BigDecimal.valueOf(-74.0060),
                        "USA", now.minus(1, ChronoUnit.HOURS)),
                createTransaction("H2",
                        BigDecimal.valueOf(34.0522), BigDecimal.valueOf(-118.2437),
                        "USA", now.minus(2, ChronoUnit.DAYS))
        );

        // Current transaction in Brazil
        Transaction txn = createTransaction("TXN002",
                BigDecimal.valueOf(-23.5505), BigDecimal.valueOf(-46.6333),
                "BRA", now);

        TransactionFeatures features = new TransactionFeatures();
        new GeoFeatures(history).extract(txn, features);

        assertEquals(1.0, features.get("new_country"), 0.001);

        // Now test with a country that IS in history
        Transaction usaTxn = createTransaction("TXN003",
                BigDecimal.valueOf(41.8781), BigDecimal.valueOf(-87.6298),
                "USA", now);

        TransactionFeatures usaFeatures = new TransactionFeatures();
        new GeoFeatures(history).extract(usaTxn, usaFeatures);

        assertEquals(0.0, usaFeatures.get("new_country"), 0.001);
    }
}

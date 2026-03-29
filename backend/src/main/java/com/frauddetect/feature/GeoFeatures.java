package com.frauddetect.feature;

import com.frauddetect.model.Transaction;
import com.frauddetect.model.TransactionFeatures;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Computes 8 geographic features (#35-42) from a transaction and the user's location history.
 *
 * Features: distance_from_last_txn_km, impossible_travel, is_international,
 * country_risk_score, new_country, new_city, distance_from_home_km, geo_velocity_kmh.
 */
public class GeoFeatures {

    /** Earth radius in kilometers for Haversine calculation. */
    private static final double EARTH_RADIUS_KM = 6371.0;

    /** Velocity threshold (km/h) above which travel is considered impossible. */
    private static final double IMPOSSIBLE_TRAVEL_VELOCITY_KMH = 900.0;

    /** Country risk scores (ISO-3 codes). */
    private static final Map<String, Double> COUNTRY_RISK = Map.ofEntries(
            Map.entry("NGA", 0.50),
            Map.entry("BRA", 0.35),
            Map.entry("IND", 0.20),
            Map.entry("ARE", 0.18),
            Map.entry("GBR", 0.12),
            Map.entry("USA", 0.10),
            Map.entry("SGP", 0.10)
    );

    private static final double DEFAULT_COUNTRY_RISK = 0.10;

    private final List<Transaction> recentTransactions;
    private final double homeLat;
    private final double homeLng;

    /**
     * @param recentTransactions the user's recent transactions, ordered newest-first
     */
    public GeoFeatures(List<Transaction> recentTransactions) {
        this.recentTransactions = recentTransactions != null ? recentTransactions : List.of();
        double[] home = computeHomeLocation(this.recentTransactions);
        this.homeLat = home[0];
        this.homeLng = home[1];
    }

    /**
     * Extracts geo features from the given transaction and populates the feature vector.
     */
    public void extract(Transaction txn, TransactionFeatures features) {
        Instant ts = txn.timestamp();
        double txnLat = safeDouble(txn.latitude());
        double txnLng = safeDouble(txn.longitude());

        // Filter to prior transactions only
        List<Transaction> prior = recentTransactions.stream()
                .filter(t -> t.timestamp().isBefore(ts))
                .toList();

        // Find the most recent prior transaction with valid coordinates
        Transaction lastTxn = null;
        for (Transaction t : prior) {
            if (t.latitude() != null && t.longitude() != null) {
                lastTxn = t;
                break; // newest-first ordering
            }
        }

        // 35. distance_from_last_txn_km
        double distFromLast = 0.0;
        if (lastTxn != null && txn.latitude() != null && txn.longitude() != null) {
            distFromLast = haversine(
                    safeDouble(lastTxn.latitude()), safeDouble(lastTxn.longitude()),
                    txnLat, txnLng
            );
        }
        features.set("distance_from_last_txn_km", distFromLast);

        // 38 (computed here for use in 36). geo_velocity_kmh
        double velocityKmh = 0.0;
        if (lastTxn != null && distFromLast > 0) {
            long secondsBetween = Duration.between(lastTxn.timestamp(), ts).getSeconds();
            if (secondsBetween > 0) {
                velocityKmh = distFromLast / (secondsBetween / 3600.0);
            }
        }
        features.set("geo_velocity_kmh", velocityKmh);

        // 36. impossible_travel: velocity > 900 km/h
        features.set("impossible_travel", velocityKmh > IMPOSSIBLE_TRAVEL_VELOCITY_KMH ? 1.0 : 0.0);

        // 37. is_international (from transaction field)
        features.set("is_international", txn.isInternational() ? 1.0 : 0.0);

        // 38. country_risk_score
        String country = txn.country() != null ? txn.country().toUpperCase() : "";
        double countryRisk = COUNTRY_RISK.getOrDefault(country, DEFAULT_COUNTRY_RISK);
        features.set("country_risk_score", countryRisk);

        // 39. new_country: country not seen in prior history
        boolean newCountry = txn.country() != null && prior.stream()
                .noneMatch(t -> txn.country().equalsIgnoreCase(t.country()));
        features.set("new_country", newCountry ? 1.0 : 0.0);

        // 40. new_city: city not seen in prior history
        boolean newCity = txn.city() != null && prior.stream()
                .noneMatch(t -> txn.city().equalsIgnoreCase(t.city()));
        features.set("new_city", newCity ? 1.0 : 0.0);

        // 41. distance_from_home_km
        double distFromHome = 0.0;
        if (txn.latitude() != null && txn.longitude() != null && (homeLat != 0.0 || homeLng != 0.0)) {
            distFromHome = haversine(homeLat, homeLng, txnLat, txnLng);
        }
        features.set("distance_from_home_km", distFromHome);
    }

    /**
     * Computes the Haversine great-circle distance between two points on Earth.
     *
     * @param lat1 latitude of point 1 in degrees
     * @param lng1 longitude of point 1 in degrees
     * @param lat2 latitude of point 2 in degrees
     * @param lng2 longitude of point 2 in degrees
     * @return distance in kilometers
     */
    static double haversine(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double radLat1 = Math.toRadians(lat1);
        double radLat2 = Math.toRadians(lat2);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(radLat1) * Math.cos(radLat2)
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_KM * c;
    }

    /**
     * Determines the user's home location as the most frequently occurring (lat, lng) pair
     * in their transaction history. Uses a grid-based approach (rounded to 2 decimal places
     * ~1.1 km resolution) to find the most common area.
     */
    private static double[] computeHomeLocation(List<Transaction> transactions) {
        if (transactions.isEmpty()) {
            return new double[]{0.0, 0.0};
        }

        // Grid-based frequency counting: round lat/lng to 2 decimals
        Map<String, int[]> gridCounts = new HashMap<>();
        Map<String, double[]> gridSums = new HashMap<>();

        for (Transaction t : transactions) {
            if (t.latitude() == null || t.longitude() == null) {
                continue;
            }
            double lat = t.latitude().doubleValue();
            double lng = t.longitude().doubleValue();
            String key = roundCoord(lat) + "," + roundCoord(lng);

            gridCounts.computeIfAbsent(key, k -> new int[]{0})[0]++;
            gridSums.computeIfAbsent(key, k -> new double[]{0.0, 0.0});
            gridSums.get(key)[0] += lat;
            gridSums.get(key)[1] += lng;
        }

        if (gridCounts.isEmpty()) {
            return new double[]{0.0, 0.0};
        }

        // Find grid cell with highest count
        String bestKey = null;
        int bestCount = 0;
        for (Map.Entry<String, int[]> entry : gridCounts.entrySet()) {
            if (entry.getValue()[0] > bestCount) {
                bestCount = entry.getValue()[0];
                bestKey = entry.getKey();
            }
        }

        // Return average lat/lng of the most frequent grid cell
        double[] sums = gridSums.get(bestKey);
        return new double[]{sums[0] / bestCount, sums[1] / bestCount};
    }

    private static String roundCoord(double value) {
        return String.format("%.2f", value);
    }

    private static double safeDouble(BigDecimal bd) {
        return bd != null ? bd.doubleValue() : 0.0;
    }
}

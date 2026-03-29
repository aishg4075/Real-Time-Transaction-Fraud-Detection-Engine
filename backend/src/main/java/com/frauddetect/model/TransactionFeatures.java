package com.frauddetect.model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Holds all 42 extracted features for a transaction.
 * Feature ordering matches the ONNX model input.
 */
public class TransactionFeatures {

    public static final String[] FEATURE_NAMES = {
        // Temporal (12)
        "hour_of_day", "day_of_week", "is_weekend", "is_night",
        "minutes_since_last_txn", "txn_count_last_1h", "txn_count_last_24h",
        "txn_count_last_7d", "amount_sum_last_1h", "amount_sum_last_24h",
        "amount_sum_last_7d", "is_first_txn",
        // Behavioral (14)
        "amount_zscore", "amount_vs_median", "amount_vs_max",
        "is_round_amount", "is_high_value", "unique_merchants_24h",
        "unique_merchants_7d", "new_merchant", "channel_frequency",
        "unusual_channel", "card_type_match", "category_frequency",
        "unusual_category", "velocity_spike",
        // Merchant (8)
        "merchant_fraud_rate", "merchant_avg_txn", "amount_vs_merchant_avg",
        "merchant_category_risk", "merchant_country_risk", "merchant_txn_volume",
        "is_high_risk_merchant", "merchant_age_days",
        // Geo (8)
        "distance_from_last_txn_km", "impossible_travel", "is_international",
        "country_risk_score", "new_country", "new_city",
        "distance_from_home_km", "geo_velocity_kmh",
    };

    private final double[] values;
    private final Map<String, Double> namedValues;

    public TransactionFeatures() {
        this.values = new double[FEATURE_NAMES.length];
        this.namedValues = new LinkedHashMap<>();
        for (String name : FEATURE_NAMES) {
            namedValues.put(name, 0.0);
        }
    }

    public void set(String featureName, double value) {
        namedValues.put(featureName, value);
        for (int i = 0; i < FEATURE_NAMES.length; i++) {
            if (FEATURE_NAMES[i].equals(featureName)) {
                values[i] = Double.isNaN(value) || Double.isInfinite(value) ? 0.0 : value;
                return;
            }
        }
    }

    public double get(String featureName) {
        return namedValues.getOrDefault(featureName, 0.0);
    }

    public double[] toArray() {
        // Sync from named values
        for (int i = 0; i < FEATURE_NAMES.length; i++) {
            double v = namedValues.getOrDefault(FEATURE_NAMES[i], 0.0);
            values[i] = Double.isNaN(v) || Double.isInfinite(v) ? 0.0 : v;
        }
        return values.clone();
    }

    public Map<String, Double> toMap() {
        return new LinkedHashMap<>(namedValues);
    }

    public int size() {
        return FEATURE_NAMES.length;
    }
}

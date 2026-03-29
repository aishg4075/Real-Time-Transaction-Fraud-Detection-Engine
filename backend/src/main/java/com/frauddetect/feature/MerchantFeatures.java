package com.frauddetect.feature;

import com.frauddetect.model.MerchantProfile;
import com.frauddetect.model.Transaction;
import com.frauddetect.model.TransactionFeatures;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * Computes 8 merchant-related features (#27-34) from a transaction and its merchant profile.
 *
 * Features: merchant_fraud_rate, merchant_avg_txn, amount_vs_merchant_avg,
 * merchant_category_risk, merchant_country_risk, merchant_txn_volume,
 * is_high_risk_merchant, merchant_age_days.
 */
public class MerchantFeatures {

    private static final double HIGH_RISK_THRESHOLD = 0.20;

    /**
     * Category risk scores -- higher values indicate riskier merchant categories.
     */
    private static final Map<String, Double> CATEGORY_RISK = Map.ofEntries(
            Map.entry("crypto_exchange", 0.55),
            Map.entry("gambling", 0.45),
            Map.entry("wire_transfer", 0.50),
            Map.entry("electronics", 0.25),
            Map.entry("travel", 0.20),
            Map.entry("fashion", 0.15),
            Map.entry("entertainment", 0.10),
            Map.entry("gas", 0.08),
            Map.entry("subscription", 0.07),
            Map.entry("pharmacy", 0.06),
            Map.entry("food", 0.05),
            Map.entry("grocery", 0.05)
    );

    /**
     * Country risk scores -- higher values indicate riskier merchant countries.
     */
    private static final Map<String, Double> COUNTRY_RISK = Map.ofEntries(
            Map.entry("NGA", 0.50),
            Map.entry("BRA", 0.35),
            Map.entry("IND", 0.20),
            Map.entry("ARE", 0.18),
            Map.entry("GBR", 0.12),
            Map.entry("USA", 0.10),
            Map.entry("SGP", 0.10)
    );

    private static final double DEFAULT_CATEGORY_RISK = 0.05;
    private static final double DEFAULT_COUNTRY_RISK = 0.10;

    private final MerchantProfile merchantProfile;

    /**
     * @param merchantProfile the merchant profile (may be null if merchant is unknown)
     */
    public MerchantFeatures(MerchantProfile merchantProfile) {
        this.merchantProfile = merchantProfile;
    }

    /**
     * Extracts merchant features from the given transaction and populates the feature vector.
     */
    public void extract(Transaction txn, TransactionFeatures features) {
        if (merchantProfile == null) {
            // Unknown merchant -- set defaults indicating higher risk
            features.set("merchant_fraud_rate", 0.0);
            features.set("merchant_avg_txn", 0.0);
            features.set("amount_vs_merchant_avg", 0.0);
            features.set("merchant_category_risk", DEFAULT_CATEGORY_RISK);
            features.set("merchant_country_risk", DEFAULT_COUNTRY_RISK);
            features.set("merchant_txn_volume", 0.0);
            features.set("is_high_risk_merchant", 0.0);
            features.set("merchant_age_days", 0.0);
            return;
        }

        // 27. merchant_fraud_rate
        double fraudRate = merchantProfile.fraudRate() != null
                ? merchantProfile.fraudRate().doubleValue() : 0.0;
        features.set("merchant_fraud_rate", fraudRate);

        // 28. merchant_avg_txn
        double avgTxn = merchantProfile.avgTransaction() != null
                ? merchantProfile.avgTransaction().doubleValue() : 0.0;
        features.set("merchant_avg_txn", avgTxn);

        // 29. amount_vs_merchant_avg: ratio of transaction amount to merchant average
        double amount = txn.amount().doubleValue();
        features.set("amount_vs_merchant_avg", avgTxn > 0 ? amount / avgTxn : 0.0);

        // 30. merchant_category_risk
        String category = merchantProfile.category() != null
                ? merchantProfile.category().toLowerCase() : "";
        double categoryRisk = CATEGORY_RISK.getOrDefault(category, DEFAULT_CATEGORY_RISK);
        features.set("merchant_category_risk", categoryRisk);

        // 31. merchant_country_risk
        String merchantCountry = merchantProfile.country() != null
                ? merchantProfile.country().toUpperCase() : "";
        double countryRisk = COUNTRY_RISK.getOrDefault(merchantCountry, DEFAULT_COUNTRY_RISK);
        features.set("merchant_country_risk", countryRisk);

        // 32. merchant_txn_volume
        features.set("merchant_txn_volume", merchantProfile.totalTransactions());

        // 33. is_high_risk_merchant: fraud rate exceeds threshold
        features.set("is_high_risk_merchant", fraudRate >= HIGH_RISK_THRESHOLD ? 1.0 : 0.0);

        // 34. merchant_age_days: days since the merchant profile was created
        if (merchantProfile.createdAt() != null) {
            long ageDays = Duration.between(merchantProfile.createdAt(), Instant.now()).toDays();
            features.set("merchant_age_days", Math.max(ageDays, 0));
        } else {
            features.set("merchant_age_days", 0.0);
        }
    }
}

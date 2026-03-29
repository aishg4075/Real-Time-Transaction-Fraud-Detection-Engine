package com.frauddetect.scoring;

import com.frauddetect.model.Transaction;
import com.frauddetect.model.TransactionFeatures;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Configurable rule engine that evaluates transactions against 10 fraud detection rules.
 * Each rule has a weight; the final rule score is the capped sum of triggered weights.
 */
@Component
public class RuleEngine {

    private static final Logger log = LoggerFactory.getLogger(RuleEngine.class);

    // --- Configurable thresholds from application.yml ---

    @Value("${fraud.rules.high-amount-threshold:5000.00}")
    private double highAmountThreshold;

    @Value("${fraud.rules.velocity-max-per-hour:10}")
    private int velocityMaxPerHour;

    @Value("#{'${fraud.rules.high-risk-countries:NGA,BRA,RUS,UKR}'.split(',')}")
    private List<String> highRiskCountries;

    @Value("#{'${fraud.rules.high-risk-categories:crypto_exchange,gambling,wire_transfer}'.split(',')}")
    private List<String> highRiskCategories;

    // --- Rule weights ---

    private static final double WEIGHT_AMOUNT_EXCEEDS_THRESHOLD = 0.25;
    private static final double WEIGHT_VELOCITY_SPIKE           = 0.30;
    private static final double WEIGHT_IMPOSSIBLE_TRAVEL        = 0.40;
    private static final double WEIGHT_HIGH_RISK_COUNTRY        = 0.20;
    private static final double WEIGHT_HIGH_RISK_CATEGORY       = 0.20;
    private static final double WEIGHT_NIGHT_TRANSACTION        = 0.15;
    private static final double WEIGHT_NEW_MERCHANT_HIGH_VALUE  = 0.20;
    private static final double WEIGHT_RAPID_SUCCESSION         = 0.25;
    private static final double WEIGHT_CROSS_BORDER_ANOMALY     = 0.20;
    private static final double WEIGHT_AMOUNT_ANOMALY           = 0.35;

    /**
     * Immutable result of a rule evaluation pass.
     */
    public record RuleResult(double ruleScore, List<String> triggeredRules) {}

    /**
     * Evaluate all 10 rules against the given transaction and its extracted features.
     *
     * @param txn      the raw transaction
     * @param features the extracted feature vector
     * @return a {@link RuleResult} containing the aggregated score and list of triggered rule names
     */
    public RuleResult evaluate(Transaction txn, TransactionFeatures features) {
        List<String> triggered = new ArrayList<>();
        double totalWeight = 0.0;

        // 1. AMOUNT_EXCEEDS_THRESHOLD
        if (txn.amount() != null && txn.amount().doubleValue() > highAmountThreshold) {
            triggered.add("AMOUNT_EXCEEDS_THRESHOLD");
            totalWeight += WEIGHT_AMOUNT_EXCEEDS_THRESHOLD;
        }

        // 2. VELOCITY_SPIKE
        if (features.get("txn_count_last_1h") > velocityMaxPerHour) {
            triggered.add("VELOCITY_SPIKE");
            totalWeight += WEIGHT_VELOCITY_SPIKE;
        }

        // 3. IMPOSSIBLE_TRAVEL
        if (features.get("impossible_travel") == 1.0) {
            triggered.add("IMPOSSIBLE_TRAVEL");
            totalWeight += WEIGHT_IMPOSSIBLE_TRAVEL;
        }

        // 4. HIGH_RISK_COUNTRY
        if (txn.country() != null && highRiskCountries.stream()
                .map(String::trim)
                .anyMatch(c -> c.equalsIgnoreCase(txn.country()))) {
            triggered.add("HIGH_RISK_COUNTRY");
            totalWeight += WEIGHT_HIGH_RISK_COUNTRY;
        }

        // 5. HIGH_RISK_CATEGORY - merchant category derived from feature vector
        double categoryRisk = features.get("merchant_category_risk");
        if (categoryRisk >= 0.8) {
            // High-risk category feature already encodes the risk; also check raw categories if available
            triggered.add("HIGH_RISK_CATEGORY");
            totalWeight += WEIGHT_HIGH_RISK_CATEGORY;
        }

        // 6. NIGHT_TRANSACTION - transaction at night with amount > 2x user median
        if (features.get("is_night") == 1.0 && features.get("amount_vs_median") > 2.0) {
            triggered.add("NIGHT_TRANSACTION");
            totalWeight += WEIGHT_NIGHT_TRANSACTION;
        }

        // 7. NEW_MERCHANT_HIGH_VALUE
        if (features.get("new_merchant") == 1.0 && features.get("is_high_value") == 1.0) {
            triggered.add("NEW_MERCHANT_HIGH_VALUE");
            totalWeight += WEIGHT_NEW_MERCHANT_HIGH_VALUE;
        }

        // 8. RAPID_SUCCESSION
        double minutesSinceLast = features.get("minutes_since_last_txn");
        if (minutesSinceLast >= 0.0 && minutesSinceLast < 2.0 && features.get("is_first_txn") != 1.0) {
            triggered.add("RAPID_SUCCESSION");
            totalWeight += WEIGHT_RAPID_SUCCESSION;
        }

        // 9. CROSS_BORDER_ANOMALY
        if (features.get("is_international") == 1.0 && features.get("new_country") == 1.0) {
            triggered.add("CROSS_BORDER_ANOMALY");
            totalWeight += WEIGHT_CROSS_BORDER_ANOMALY;
        }

        // 10. AMOUNT_ANOMALY
        if (features.get("amount_zscore") > 3.0) {
            triggered.add("AMOUNT_ANOMALY");
            totalWeight += WEIGHT_AMOUNT_ANOMALY;
        }

        double ruleScore = Math.min(1.0, totalWeight);

        log.debug("Rule evaluation complete: score={}, triggered={}", ruleScore, triggered);
        return new RuleResult(ruleScore, triggered);
    }
}

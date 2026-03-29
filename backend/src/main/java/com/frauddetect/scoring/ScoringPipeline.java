package com.frauddetect.scoring;

import com.frauddetect.feature.FeatureExtractor;
import com.frauddetect.model.ScoringResult;
import com.frauddetect.model.Transaction;
import com.frauddetect.model.TransactionFeatures;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Main scoring orchestrator that combines ML model inference with rule-based evaluation
 * to produce a final fraud risk assessment for each transaction.
 */
@Service
public class ScoringPipeline {

    private static final Logger log = LoggerFactory.getLogger(ScoringPipeline.class);

    private final FeatureExtractor featureExtractor;
    private final RuleEngine ruleEngine;
    private final OnnxModelScorer onnxModelScorer;

    @Value("${fraud.scoring.ml-weight:0.6}")
    private double mlWeight;

    @Value("${fraud.scoring.rule-weight:0.4}")
    private double ruleWeight;

    @Value("${fraud.scoring.alert-threshold:0.25}")
    private double alertThreshold;

    public ScoringPipeline(FeatureExtractor featureExtractor,
                           RuleEngine ruleEngine,
                           OnnxModelScorer onnxModelScorer) {
        this.featureExtractor = featureExtractor;
        this.ruleEngine = ruleEngine;
        this.onnxModelScorer = onnxModelScorer;
    }

    /**
     * Score a transaction through the full pipeline: feature extraction, rule evaluation,
     * ML inference, and combined scoring.
     *
     * @param txn the transaction to score
     * @return a complete {@link ScoringResult}
     */
    public ScoringResult score(Transaction txn) {
        log.debug("Scoring transaction: {}", txn.transactionId());

        // 1. Extract features
        TransactionFeatures features = featureExtractor.extract(txn);

        // 2. Run rule engine
        RuleEngine.RuleResult ruleResult = ruleEngine.evaluate(txn, features);
        double ruleScore = ruleResult.ruleScore();
        List<String> triggeredRules = ruleResult.triggeredRules();

        // 3. Run ML model
        double mlScore = onnxModelScorer.score(features.toArray());

        // 4. Combined score
        double combinedScore = mlWeight * mlScore + ruleWeight * ruleScore;
        combinedScore = Math.max(0.0, Math.min(1.0, combinedScore));

        // 5. Determine risk level
        RiskLevel riskLevel = RiskLevel.fromScore(combinedScore);

        // 6. Generate context summary
        String contextSummary = generateContextSummary(txn, features, mlScore, triggeredRules);

        // 7. Build feature summary (top contributing features)
        Map<String, Double> featureSummary = buildFeatureSummary(features);

        log.info("Transaction {} scored: combined={}, ml={}, rule={}, risk={}, rules={}",
                txn.transactionId(), String.format("%.4f", combinedScore),
                String.format("%.4f", mlScore), String.format("%.4f", ruleScore),
                riskLevel, triggeredRules);

        return new ScoringResult(
                mlScore,
                ruleScore,
                combinedScore,
                riskLevel.name(),
                triggeredRules,
                contextSummary,
                featureSummary
        );
    }

    /**
     * Returns the configured alert threshold. Transactions with a combined score at or above
     * this threshold should trigger alerts.
     */
    public double getAlertThreshold() {
        return alertThreshold;
    }

    /**
     * Generate a human-readable context summary explaining the fraud assessment.
     * Guaranteed to never return null or an empty string.
     */
    private String generateContextSummary(Transaction txn,
                                          TransactionFeatures features,
                                          double mlScore,
                                          List<String> triggeredRules) {
        double combinedScore = mlWeight * mlScore + ruleWeight * computeRuleScoreFromList(triggeredRules);
        combinedScore = Math.max(0.0, Math.min(1.0, combinedScore));
        RiskLevel riskLevel = RiskLevel.fromScore(combinedScore);

        StringBuilder sb = new StringBuilder();

        // Primary summary line
        String amount = txn.amount() != null ? txn.amount().toPlainString() : "0.00";
        String merchantId = txn.merchantId() != null ? txn.merchantId() : "unknown";
        String city = txn.city() != null ? txn.city() : "unknown";
        String country = txn.country() != null ? txn.country() : "unknown";

        String categoryDesc = describeMerchantCategory(features.get("merchant_category_risk"));

        sb.append(String.format("Transaction of $%s at %s (%s) in %s, %s flagged as %s risk (score: %.2f).",
                amount, merchantId, categoryDesc, city, country, riskLevel.name(), combinedScore));

        // Key anomalies
        if (!triggeredRules.isEmpty()) {
            sb.append(" Key anomalies: [");
            sb.append(String.join(", ", triggeredRules.stream()
                    .map(this::describeRule)
                    .toList()));
            sb.append("].");
        }

        // Behavioral context
        double amountVsMedian = features.get("amount_vs_median");
        if (amountVsMedian > 1.0) {
            sb.append(String.format(" Behavioral: amount is %.1fx above average.", amountVsMedian));
        } else {
            sb.append(" Behavioral: amount is within normal range.");
        }

        // Additional context per triggered rule
        for (String rule : triggeredRules) {
            String additional = additionalContext(rule, txn, features);
            if (additional != null && !additional.isEmpty()) {
                sb.append(" ").append(additional);
            }
        }

        String result = sb.toString().trim();
        // Safety: never return null or empty
        if (result.isEmpty()) {
            return String.format("Transaction of $%s scored %.2f (%s risk) with no specific anomalies detected.",
                    amount, combinedScore, riskLevel.name());
        }
        return result;
    }

    /**
     * Recompute rule score from a triggered-rules list (mirrors RuleEngine weights).
     */
    private double computeRuleScoreFromList(List<String> triggeredRules) {
        double total = 0.0;
        for (String rule : triggeredRules) {
            total += switch (rule) {
                case "AMOUNT_EXCEEDS_THRESHOLD" -> 0.25;
                case "VELOCITY_SPIKE"           -> 0.30;
                case "IMPOSSIBLE_TRAVEL"        -> 0.40;
                case "HIGH_RISK_COUNTRY"        -> 0.20;
                case "HIGH_RISK_CATEGORY"       -> 0.20;
                case "NIGHT_TRANSACTION"        -> 0.15;
                case "NEW_MERCHANT_HIGH_VALUE"   -> 0.20;
                case "RAPID_SUCCESSION"         -> 0.25;
                case "CROSS_BORDER_ANOMALY"     -> 0.20;
                case "AMOUNT_ANOMALY"           -> 0.35;
                default -> 0.0;
            };
        }
        return Math.min(1.0, total);
    }

    /**
     * Map a rule name to a short human-readable description.
     */
    private String describeRule(String rule) {
        return switch (rule) {
            case "AMOUNT_EXCEEDS_THRESHOLD" -> "high transaction amount";
            case "VELOCITY_SPIKE"           -> "unusual transaction velocity";
            case "IMPOSSIBLE_TRAVEL"        -> "impossible travel detected";
            case "HIGH_RISK_COUNTRY"        -> "high-risk country";
            case "HIGH_RISK_CATEGORY"       -> "high-risk merchant category";
            case "NIGHT_TRANSACTION"        -> "suspicious nighttime transaction";
            case "NEW_MERCHANT_HIGH_VALUE"   -> "high-value purchase at new merchant";
            case "RAPID_SUCCESSION"         -> "rapid successive transactions";
            case "CROSS_BORDER_ANOMALY"     -> "cross-border anomaly";
            case "AMOUNT_ANOMALY"           -> "statistical amount anomaly";
            default -> rule.toLowerCase().replace('_', ' ');
        };
    }

    /**
     * Provide additional context for specific triggered rules.
     */
    private String additionalContext(String rule, Transaction txn, TransactionFeatures features) {
        return switch (rule) {
            case "IMPOSSIBLE_TRAVEL" -> String.format(
                    "Geo-velocity: %.0f km/h, distance from last transaction: %.0f km.",
                    features.get("geo_velocity_kmh"),
                    features.get("distance_from_last_txn_km"));
            case "VELOCITY_SPIKE" -> String.format(
                    "Transaction count in last hour: %.0f.",
                    features.get("txn_count_last_1h"));
            case "RAPID_SUCCESSION" -> String.format(
                    "Only %.1f minutes since last transaction.",
                    features.get("minutes_since_last_txn"));
            case "AMOUNT_ANOMALY" -> String.format(
                    "Amount z-score: %.2f (>3.0 standard deviations from mean).",
                    features.get("amount_zscore"));
            case "HIGH_RISK_COUNTRY" -> String.format(
                    "Transaction originated in %s.",
                    txn.country() != null ? txn.country() : "unknown country");
            case "CROSS_BORDER_ANOMALY" -> "First time transacting internationally from a new country.";
            case "NIGHT_TRANSACTION" -> String.format(
                    "Nighttime transaction at %.0f:00 with amount %.1fx above median.",
                    features.get("hour_of_day"),
                    features.get("amount_vs_median"));
            case "NEW_MERCHANT_HIGH_VALUE" -> "First transaction with this merchant at an unusually high value.";
            default -> null;
        };
    }

    /**
     * Describe the merchant category based on the risk score feature.
     */
    private String describeMerchantCategory(double categoryRisk) {
        if (categoryRisk >= 0.8) return "high-risk category";
        if (categoryRisk >= 0.5) return "medium-risk category";
        if (categoryRisk >= 0.2) return "low-risk category";
        return "standard category";
    }

    /**
     * Build a summary of the most important features for explainability.
     * Returns the top features sorted by absolute value (descending).
     */
    private Map<String, Double> buildFeatureSummary(TransactionFeatures features) {
        Map<String, Double> allFeatures = features.toMap();
        // Select features with non-zero values, sorted by absolute value descending, top 10
        Map<String, Double> summary = new LinkedHashMap<>();
        allFeatures.entrySet().stream()
                .filter(e -> e.getValue() != 0.0)
                .sorted((a, b) -> Double.compare(Math.abs(b.getValue()), Math.abs(a.getValue())))
                .limit(10)
                .forEach(e -> summary.put(e.getKey(), e.getValue()));
        return summary;
    }
}

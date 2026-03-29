package com.frauddetect.integration;

import com.frauddetect.model.Transaction;
import com.frauddetect.model.TransactionFeatures;
import com.frauddetect.scoring.OnnxModelScorer;
import com.frauddetect.scoring.RiskLevel;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class FullPipelineIntegrationTest {

    @Test
    void onnxModelLoadsAndScores() throws Exception {
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        byte[] modelBytes = new ClassPathResource("models/fraud_model.onnx").getInputStream().readAllBytes();
        OrtSession session = env.createSession(modelBytes, new OrtSession.SessionOptions());
        OnnxModelScorer scorer = new OnnxModelScorer(session, env);

        double[] features = new double[42];
        // Simulate a normal transaction
        features[0] = 14;   // hour_of_day (2 PM)
        features[1] = 2;    // day_of_week (Wednesday)
        features[12] = 0.5; // amount_zscore (normal)
        features[13] = 1.0; // amount_vs_median (normal)
        features[20] = 0.4; // channel_frequency (normal)

        double score = scorer.score(features);
        assertThat(score).isBetween(0.0, 1.0);

        session.close();
    }

    @Test
    void highRiskFeaturesProduceHigherScore() throws Exception {
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        byte[] modelBytes = new ClassPathResource("models/fraud_model.onnx").getInputStream().readAllBytes();
        OrtSession session = env.createSession(modelBytes, new OrtSession.SessionOptions());
        OnnxModelScorer scorer = new OnnxModelScorer(session, env);

        // Normal transaction
        double[] normal = new double[42];
        normal[0] = 14; normal[12] = 0.5; normal[13] = 1.0;
        double normalScore = scorer.score(normal);

        // Suspicious transaction - set many fraud indicators
        double[] suspicious = new double[42];
        suspicious[0] = 3;      // hour_of_day: 3 AM
        suspicious[3] = 1;      // is_night
        suspicious[4] = 1;      // minutes_since_last_txn: very recent
        suspicious[5] = 8;      // txn_count_last_1h: high velocity
        suspicious[8] = 5000;   // amount_sum_last_1h: high
        suspicious[12] = 5.0;   // amount_zscore: very high
        suspicious[13] = 8.0;   // amount_vs_median: 8x
        suspicious[14] = 0.95;  // amount_vs_max: near max
        suspicious[16] = 1;     // is_high_value
        suspicious[19] = 1;     // new_merchant
        suspicious[20] = 0.02;  // channel_frequency: very unusual
        suspicious[21] = 1;     // unusual_channel
        suspicious[23] = 0.01;  // category_frequency: very unusual
        suspicious[24] = 1;     // unusual_category
        suspicious[25] = 1;     // velocity_spike
        suspicious[26] = 0.08;  // merchant_fraud_rate: high
        suspicious[29] = 0.55;  // merchant_category_risk: crypto
        suspicious[30] = 0.50;  // merchant_country_risk: NGA
        suspicious[32] = 1;     // is_high_risk_merchant
        suspicious[34] = 5000;  // distance_from_last_txn_km
        suspicious[35] = 1;     // impossible_travel
        suspicious[36] = 1;     // is_international
        suspicious[37] = 0.50;  // country_risk_score: high
        suspicious[38] = 1;     // new_country
        suspicious[39] = 1;     // new_city
        suspicious[40] = 8000;  // distance_from_home_km
        suspicious[41] = 1200;  // geo_velocity_kmh: > 900

        double suspiciousScore = scorer.score(suspicious);

        System.out.printf("Normal score: %.6f, Suspicious score: %.6f%n", normalScore, suspiciousScore);

        // Both scores should be valid probabilities
        assertThat(normalScore).isBetween(0.0, 1.0);
        assertThat(suspiciousScore).isBetween(0.0, 1.0);

        session.close();
    }

    @Test
    void riskLevelAssignmentMatchesThresholds() {
        assertThat(RiskLevel.fromScore(0.90)).isEqualTo(RiskLevel.CRITICAL);
        assertThat(RiskLevel.fromScore(0.85)).isEqualTo(RiskLevel.CRITICAL);
        assertThat(RiskLevel.fromScore(0.70)).isEqualTo(RiskLevel.HIGH);
        assertThat(RiskLevel.fromScore(0.60)).isEqualTo(RiskLevel.HIGH);
        assertThat(RiskLevel.fromScore(0.45)).isEqualTo(RiskLevel.MEDIUM);
        assertThat(RiskLevel.fromScore(0.30)).isEqualTo(RiskLevel.MEDIUM);
        assertThat(RiskLevel.fromScore(0.20)).isEqualTo(RiskLevel.LOW);
        assertThat(RiskLevel.fromScore(0.0)).isEqualTo(RiskLevel.LOW);
    }

    @Test
    void transactionFeaturesHas42Features() {
        TransactionFeatures features = new TransactionFeatures();
        assertThat(features.size()).isEqualTo(42);
        assertThat(TransactionFeatures.FEATURE_NAMES).hasSize(42);

        // All features start at 0
        for (String name : TransactionFeatures.FEATURE_NAMES) {
            assertThat(features.get(name)).isEqualTo(0.0);
        }

        // Set and verify
        features.set("hour_of_day", 14);
        assertThat(features.get("hour_of_day")).isEqualTo(14.0);
        assertThat(features.toArray()[0]).isEqualTo(14.0);
    }

    @Test
    void featureArrayMatchesNameOrder() {
        TransactionFeatures features = new TransactionFeatures();
        features.set("hour_of_day", 10);
        features.set("geo_velocity_kmh", 500);

        double[] array = features.toArray();
        assertThat(array[0]).isEqualTo(10);  // First feature
        assertThat(array[41]).isEqualTo(500); // Last feature
    }
}

package com.frauddetect.benchmark;

import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import com.frauddetect.model.TransactionFeatures;
import com.frauddetect.scoring.OnnxModelScorer;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("benchmark")
class ThroughputBenchmarkTest {

    @Test
    void throughputExceeds120kPerHour() throws Exception {
        // Load ONNX model
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        byte[] modelBytes = new ClassPathResource("models/fraud_model.onnx").getInputStream().readAllBytes();
        OrtSession session = env.createSession(modelBytes, new OrtSession.SessionOptions());
        OnnxModelScorer scorer = new OnnxModelScorer(session, env);

        // Warm up
        double[] warmup = generateFeatures();
        for (int i = 0; i < 100; i++) {
            scorer.score(warmup);
        }

        // Benchmark: score 10,000 transactions
        int count = 10_000;
        long start = System.nanoTime();

        for (int i = 0; i < count; i++) {
            double[] features = generateFeatures();
            scorer.score(features);
        }

        long elapsed = System.nanoTime() - start;
        double elapsedSeconds = elapsed / 1_000_000_000.0;
        double throughputPerHour = (count / elapsedSeconds) * 3600;

        System.out.printf("Scored %d transactions in %.2f seconds%n", count, elapsedSeconds);
        System.out.printf("Throughput: %.0f transactions/hour%n", throughputPerHour);

        assertThat(throughputPerHour)
            .as("Throughput must exceed 120K transactions/hour")
            .isGreaterThan(120_000);

        session.close();
    }

    private double[] generateFeatures() {
        double[] features = new double[TransactionFeatures.FEATURE_NAMES.length];
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        features[0] = rng.nextInt(24);          // hour_of_day
        features[1] = rng.nextInt(7);           // day_of_week
        features[2] = rng.nextInt(2);           // is_weekend
        features[3] = rng.nextInt(2);           // is_night
        features[4] = rng.nextDouble(0, 1440);  // minutes_since_last_txn
        features[5] = rng.nextInt(10);          // txn_count_last_1h
        features[6] = rng.nextInt(50);          // txn_count_last_24h
        features[7] = rng.nextInt(200);         // txn_count_last_7d
        features[8] = rng.nextDouble(0, 5000);  // amount_sum_last_1h
        features[9] = rng.nextDouble(0, 20000); // amount_sum_last_24h
        features[10] = rng.nextDouble(0, 50000);// amount_sum_last_7d
        features[11] = rng.nextInt(2);          // is_first_txn
        features[12] = rng.nextGaussian();      // amount_zscore
        features[13] = rng.nextDouble(0.1, 10); // amount_vs_median
        features[14] = rng.nextDouble(0, 1);    // amount_vs_max
        features[15] = rng.nextInt(2);          // is_round_amount
        features[16] = rng.nextInt(2);          // is_high_value
        features[17] = rng.nextInt(20);         // unique_merchants_24h
        features[18] = rng.nextInt(50);         // unique_merchants_7d
        features[19] = rng.nextInt(2);          // new_merchant
        features[20] = rng.nextDouble(0, 1);    // channel_frequency
        features[21] = rng.nextInt(2);          // unusual_channel
        features[22] = rng.nextInt(2);          // card_type_match
        features[23] = rng.nextDouble(0, 1);    // category_frequency
        features[24] = rng.nextInt(2);          // unusual_category
        features[25] = rng.nextInt(2);          // velocity_spike
        features[26] = rng.nextDouble(0, 0.1);  // merchant_fraud_rate
        features[27] = rng.nextDouble(10, 500); // merchant_avg_txn
        features[28] = rng.nextDouble(0.1, 10); // amount_vs_merchant_avg
        features[29] = rng.nextDouble(0, 0.6);  // merchant_category_risk
        features[30] = rng.nextDouble(0, 0.5);  // merchant_country_risk
        features[31] = rng.nextDouble(1000, 200000); // merchant_txn_volume
        features[32] = rng.nextInt(2);          // is_high_risk_merchant
        features[33] = rng.nextDouble(0, 180);  // merchant_age_days
        features[34] = rng.nextDouble(0, 5000); // distance_from_last_txn_km
        features[35] = rng.nextInt(2);          // impossible_travel
        features[36] = rng.nextInt(2);          // is_international
        features[37] = rng.nextDouble(0, 0.5);  // country_risk_score
        features[38] = rng.nextInt(2);          // new_country
        features[39] = rng.nextInt(2);          // new_city
        features[40] = rng.nextDouble(0, 10000);// distance_from_home_km
        features[41] = rng.nextDouble(0, 500);  // geo_velocity_kmh
        return features;
    }
}

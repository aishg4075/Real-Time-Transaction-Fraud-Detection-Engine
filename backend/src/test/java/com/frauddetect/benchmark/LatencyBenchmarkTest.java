package com.frauddetect.benchmark;

import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import com.frauddetect.model.TransactionFeatures;
import com.frauddetect.scoring.OnnxModelScorer;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("benchmark")
class LatencyBenchmarkTest {

    @Test
    void p95ScoringLatencyUnder50ms() throws Exception {
        // Load ONNX model
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        byte[] modelBytes = new ClassPathResource("models/fraud_model.onnx").getInputStream().readAllBytes();
        OrtSession session = env.createSession(modelBytes, new OrtSession.SessionOptions());
        OnnxModelScorer scorer = new OnnxModelScorer(session, env);

        // Warm up with 100 dummy inferences
        for (int i = 0; i < 100; i++) {
            scorer.score(generateFeatures());
        }

        // Measure 1000 scoring latencies
        int count = 1000;
        long[] latencies = new long[count];

        for (int i = 0; i < count; i++) {
            double[] features = generateFeatures();
            long start = System.nanoTime();
            double score = scorer.score(features);
            long elapsed = System.nanoTime() - start;
            latencies[i] = elapsed / 1_000_000; // Convert to ms

            // Verify output is valid
            assertThat(score).isBetween(0.0, 1.0);
        }

        Arrays.sort(latencies);
        long p50 = latencies[count / 2];
        long p95 = latencies[(int) (count * 0.95)];
        long p99 = latencies[(int) (count * 0.99)];
        long max = latencies[count - 1];

        System.out.printf("Scoring latency (ms) - p50: %d, p95: %d, p99: %d, max: %d%n", p50, p95, p99, max);

        assertThat(p95)
            .as("p95 scoring latency must be under 50ms")
            .isLessThan(50);

        session.close();
    }

    private double[] generateFeatures() {
        double[] features = new double[TransactionFeatures.FEATURE_NAMES.length];
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int i = 0; i < features.length; i++) {
            features[i] = rng.nextDouble(-5, 100);
        }
        return features;
    }
}

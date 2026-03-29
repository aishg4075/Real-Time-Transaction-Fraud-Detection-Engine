package com.frauddetect.scoring;

import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import org.junit.jupiter.api.*;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class OnnxModelScorerTest {

    private static OrtEnvironment environment;
    private static OrtSession session;
    private static OnnxModelScorer scorer;

    @BeforeAll
    static void setUpModel() throws OrtException, IOException {
        environment = OrtEnvironment.getEnvironment();
        ClassPathResource resource = new ClassPathResource("models/fraud_model.onnx");
        byte[] modelBytes = resource.getInputStream().readAllBytes();
        session = environment.createSession(modelBytes, new OrtSession.SessionOptions());
        scorer = new OnnxModelScorer(session, environment);
    }

    @AfterAll
    static void tearDown() throws OrtException {
        if (session != null) session.close();
        if (environment != null) environment.close();
    }

    @Test
    @DisplayName("Scoring with real ONNX model returns a valid probability")
    void scoringWithRealModel() {
        double[] features = new double[42];
        // Set some non-zero features to simulate a realistic transaction
        features[0] = 14.0;  // hour_of_day
        features[1] = 3.0;   // day_of_week
        features[4] = 30.0;  // minutes_since_last_txn
        features[12] = 1.5;  // amount_zscore

        double score = scorer.score(features);

        assertTrue(score >= 0.0, "Score should be >= 0, was " + score);
        assertTrue(score <= 1.0, "Score should be <= 1, was " + score);
    }

    @Test
    @DisplayName("Parallel scoring is thread-safe")
    void threadSafetyParallelScoring() throws InterruptedException, ExecutionException {
        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        List<Future<Double>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            final int idx = i;
            futures.add(executor.submit(() -> {
                double[] features = new double[42];
                features[0] = idx;              // vary hour_of_day
                features[12] = idx * 0.5;       // vary amount_zscore
                return scorer.score(features);
            }));
        }

        executor.shutdown();
        assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));

        for (Future<Double> future : futures) {
            double score = future.get();
            assertTrue(score >= 0.0 && score <= 1.0,
                    "Each thread's score should be in [0,1], was " + score);
        }
    }

    @Test
    @DisplayName("Output is always between 0 and 1 for various inputs")
    void outputBetweenZeroAndOne() {
        // Test with all zeros
        double scoreZeros = scorer.score(new double[42]);
        assertTrue(scoreZeros >= 0.0 && scoreZeros <= 1.0);

        // Test with high-risk features
        double[] highRisk = new double[42];
        highRisk[12] = 10.0;  // extreme z-score
        highRisk[3] = 1.0;    // is_night
        highRisk[2] = 1.0;    // is_weekend
        highRisk[16] = 1.0;   // is_high_value
        highRisk[19] = 1.0;   // new_merchant
        highRisk[33] = 1.0;   // impossible_travel
        double scoreHighRisk = scorer.score(highRisk);
        assertTrue(scoreHighRisk >= 0.0 && scoreHighRisk <= 1.0);

        // Test with negative values
        double[] negative = new double[42];
        negative[12] = -5.0;
        double scoreNeg = scorer.score(negative);
        assertTrue(scoreNeg >= 0.0 && scoreNeg <= 1.0);
    }
}

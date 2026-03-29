package com.frauddetect.benchmark;

import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import com.frauddetect.model.TransactionFeatures;
import com.frauddetect.scoring.OnnxModelScorer;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Additional performance and reliability benchmarks for the ONNX scoring layer.
 */
@Tag("benchmark")
class AdditionalBenchmarkTest {

    /**
     * Measure the time it takes to load the ONNX model from the classpath.
     * Model loading should complete within 5 seconds even on modest hardware.
     */
    @Test
    void testOnnxModelLoadTime() throws Exception {
        long start = System.nanoTime();

        OrtEnvironment env = OrtEnvironment.getEnvironment();
        byte[] modelBytes = new ClassPathResource("models/fraud_model.onnx")
                .getInputStream().readAllBytes();
        OrtSession session = env.createSession(modelBytes, new OrtSession.SessionOptions());

        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        System.out.printf("ONNX model loaded in %d ms%n", elapsedMs);
        assertThat(elapsedMs)
                .as("Model load time must be under 5 seconds")
                .isLessThan(5_000);

        session.close();
    }

    /**
     * Score the exact same feature vector 100 times and verify that the model
     * returns the identical result each time (deterministic inference).
     */
    @Test
    void testFeatureExtractionIsConsistent() throws Exception {
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        byte[] modelBytes = new ClassPathResource("models/fraud_model.onnx")
                .getInputStream().readAllBytes();
        OrtSession session = env.createSession(modelBytes, new OrtSession.SessionOptions());
        OnnxModelScorer scorer = new OnnxModelScorer(session, env);

        double[] fixedFeatures = generateFeatures(42);

        double referenceScore = scorer.score(fixedFeatures);

        for (int i = 0; i < 100; i++) {
            double score = scorer.score(fixedFeatures);
            assertThat(score)
                    .as("Score at iteration %d must equal reference score", i)
                    .isEqualTo(referenceScore);
        }

        session.close();
    }

    /**
     * Run 4 threads scoring concurrently.  Verify that no exceptions occur and
     * every returned score is in the valid [0, 1] range.
     * OrtSession.run is documented as thread-safe, so this validates real-world
     * concurrent usage.
     */
    @Test
    void testConcurrentScoring() throws Exception {
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        byte[] modelBytes = new ClassPathResource("models/fraud_model.onnx")
                .getInputStream().readAllBytes();
        OrtSession session = env.createSession(modelBytes, new OrtSession.SessionOptions());
        OnnxModelScorer scorer = new OnnxModelScorer(session, env);

        int threadCount = 4;
        int scoresPerThread = 250;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        List<Callable<List<Double>>> tasks = new ArrayList<>();
        for (int t = 0; t < threadCount; t++) {
            tasks.add(() -> {
                List<Double> scores = new ArrayList<>();
                for (int i = 0; i < scoresPerThread; i++) {
                    double[] features = generateFeatures(TransactionFeatures.FEATURE_NAMES.length);
                    double score = scorer.score(features);
                    scores.add(score);
                }
                return scores;
            });
        }

        List<Future<List<Double>>> futures = executor.invokeAll(tasks);
        executor.shutdown();

        int totalScored = 0;
        for (Future<List<Double>> future : futures) {
            List<Double> scores = future.get(); // will rethrow any exception from the callable
            for (double score : scores) {
                assertThat(score).isBetween(0.0, 1.0);
                totalScored++;
            }
        }

        assertThat(totalScored).isEqualTo(threadCount * scoresPerThread);
        System.out.printf("Successfully scored %d transactions across %d concurrent threads%n",
                totalScored, threadCount);

        session.close();
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    private static double[] generateFeatures(int length) {
        double[] features = new double[length];
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int i = 0; i < length; i++) {
            features[i] = rng.nextDouble(-5, 100);
        }
        return features;
    }
}

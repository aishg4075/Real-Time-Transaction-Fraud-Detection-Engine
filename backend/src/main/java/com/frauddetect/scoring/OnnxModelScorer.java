package com.frauddetect.scoring;

import ai.onnxruntime.OnnxSequence;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OnnxValue;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Scores a feature vector against the ONNX fraud detection model.
 * Thread-safe: {@link OrtSession#run} is safe for concurrent access.
 */
@Component
public class OnnxModelScorer {

    private static final Logger log = LoggerFactory.getLogger(OnnxModelScorer.class);

    private final OrtSession session;
    private final OrtEnvironment environment;

    public OnnxModelScorer(OrtSession session, OrtEnvironment environment) {
        this.session = session;
        this.environment = environment;
    }

    public double score(double[] features) {
        try {
            float[][] inputData = new float[1][features.length];
            for (int i = 0; i < features.length; i++) {
                inputData[0][i] = (float) features[i];
            }

            String inputName = session.getInputNames().iterator().next();

            try (OnnxTensor tensor = OnnxTensor.createTensor(environment, inputData)) {
                Map<String, OnnxTensor> inputs = Collections.singletonMap(inputName, tensor);

                try (OrtSession.Result result = session.run(inputs)) {
                    // Try multiple approaches to extract the fraud probability
                    return extractProbability(result);
                }
            }
        } catch (OrtException e) {
            log.error("ONNX model inference failed: {}", e.getMessage(), e);
            return 0.0;
        } catch (Exception e) {
            log.error("Unexpected error during ONNX scoring: {}", e.getMessage(), e);
            return 0.0;
        }
    }

    @SuppressWarnings("unchecked")
    private double extractProbability(OrtSession.Result result) throws OrtException {
        // Output 1 is the probabilities. Get the raw OnnxValue.
        OnnxValue probOutput = result.get(1);

        // Approach 1: If it's an OnnxSequence, iterate it properly
        if (probOutput instanceof OnnxSequence seq) {
            List<? extends OnnxValue> elements = seq.getValue();
            log.debug("ONNX sequence: size={}, elements class={}",
                elements.size(), elements.isEmpty() ? "empty" : elements.get(0).getClass().getName());

            if (!elements.isEmpty()) {
                Object first = elements.get(0);
                // OnnxSequence of OnnxMaps
                if (first instanceof ai.onnxruntime.OnnxMap onnxMap) {
                    Map<?, ?> mapVal = (Map<?, ?>) onnxMap.getValue();
                    return extractFromMap(mapVal);
                }
                // Sometimes getValue() on sequence returns raw objects
                if (first instanceof Map<?, ?> map) {
                    return extractFromMap(map);
                }
            }

            // Try getting the raw value of the sequence as a whole
            Object rawSeq = probOutput.getValue();
            if (rawSeq instanceof List<?> rawList && !rawList.isEmpty()) {
                Object rawFirst = rawList.get(0);
                if (rawFirst instanceof Map<?, ?> map) {
                    return extractFromMap(map);
                }
            }
        }

        // Approach 2: If it's a tensor
        if (probOutput instanceof OnnxTensor onnxTensor) {
            Object val = onnxTensor.getValue();
            if (val instanceof float[][] probs) {
                return probs[0].length > 1 ? probs[0][1] : probs[0][0];
            }
            if (val instanceof float[] probs) {
                return probs.length > 1 ? probs[1] : probs[0];
            }
        }

        // Approach 3: Generic getValue()
        Object raw = probOutput.getValue();
        if (raw instanceof List<?> list && !list.isEmpty()) {
            Object elem = list.get(0);
            if (elem instanceof Map<?, ?> map) {
                return extractFromMap(map);
            }
            // Flat list of numbers
            if (elem instanceof Number && list.size() >= 2) {
                return ((Number) list.get(1)).doubleValue();
            }
        }
        if (raw instanceof float[][] probs) {
            return probs[0].length > 1 ? probs[0][1] : probs[0][0];
        }

        log.warn("Could not extract probability. Output info: type={}, class={}",
            probOutput.getInfo(), raw != null ? raw.getClass().getName() : "null");
        return 0.0;
    }

    private double extractFromMap(Map<?, ?> map) {
        for (var entry : map.entrySet()) {
            if ("1".equals(entry.getKey().toString())) {
                if (entry.getValue() instanceof Number n) return n.doubleValue();
            }
        }
        // Fallback: second value
        if (map.size() == 2) {
            var it = map.values().iterator();
            it.next();
            Object v = it.next();
            if (v instanceof Number n) return n.doubleValue();
        }
        return 0.0;
    }
}

package com.frauddetect.config;

import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;

@Configuration
public class OnnxModelConfig {

    private static final Logger log = LoggerFactory.getLogger(OnnxModelConfig.class);

    private OrtEnvironment environment;
    private OrtSession session;

    @Bean
    public OrtEnvironment ortEnvironment() {
        environment = OrtEnvironment.getEnvironment();
        return environment;
    }

    @Bean
    public OrtSession ortSession(OrtEnvironment env) throws OrtException, IOException {
        ClassPathResource resource = new ClassPathResource("models/fraud_model.onnx");
        byte[] modelBytes = resource.getInputStream().readAllBytes();
        session = env.createSession(modelBytes, new OrtSession.SessionOptions());
        log.info("ONNX model loaded: {} inputs, {} outputs",
            session.getNumInputs(), session.getNumOutputs());
        return session;
    }

    @PreDestroy
    public void cleanup() {
        if (session != null) {
            try {
                session.close();
            } catch (OrtException e) {
                log.warn("Error closing ONNX session", e);
            }
        }
        if (environment != null) {
            environment.close();
        }
    }
}

package com.frauddetect.controller;

import com.frauddetect.kafka.TransactionConsumer.AlertCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@RestController
@RequestMapping("/api/stream")
public class SseController {

    private static final Logger log = LoggerFactory.getLogger(SseController.class);
    private static final long SSE_TIMEOUT = 30 * 60 * 1000L; // 30 minutes

    private final CopyOnWriteArrayList<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    @GetMapping(value = "/alerts", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamAlerts() {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);
        emitters.add(emitter);

        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));

        log.debug("SSE client connected. Active connections: {}", emitters.size());
        return emitter;
    }

    @EventListener
    public void onAlertCreated(AlertCreatedEvent event) {
        Map<String, Object> data = Map.of(
            "alertId", event.alert().id().toString(),
            "transactionId", event.transaction().transactionId(),
            "riskLevel", event.alert().riskLevel(),
            "riskScore", event.alert().riskScore(),
            "amount", event.transaction().amount(),
            "merchantId", event.transaction().merchantId(),
            "status", event.alert().status(),
            "createdAt", event.alert().createdAt() != null ? event.alert().createdAt().toString() : ""
        );

        broadcast("alert", data);
    }

    @Scheduled(fixedRate = 30000)
    public void sendHeartbeat() {
        broadcast("heartbeat", Map.of("timestamp", System.currentTimeMillis()));
    }

    private void broadcast(String eventName, Object data) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name(eventName).data(data));
            } catch (IOException e) {
                emitters.remove(emitter);
            }
        }
    }
}

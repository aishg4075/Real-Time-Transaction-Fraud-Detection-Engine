package com.frauddetect.controller;

import com.frauddetect.kafka.TransactionProducer;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/simulate")
@PreAuthorize("hasRole('ADMIN')")
public class SimulationController {

    private final TransactionProducer producer;

    public SimulationController(TransactionProducer producer) {
        this.producer = producer;
    }

    @PostMapping("/transactions")
    public ResponseEntity<Map<String, Object>> simulateTransactions(
        @RequestParam(defaultValue = "100") int count
    ) {
        List<String> ids = producer.generateAndSend(count);
        return ResponseEntity.ok(Map.of(
            "count", ids.size(),
            "message", "Published " + ids.size() + " transactions to Kafka"
        ));
    }
}

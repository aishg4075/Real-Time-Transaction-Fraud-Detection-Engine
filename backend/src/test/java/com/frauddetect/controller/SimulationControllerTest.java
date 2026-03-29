package com.frauddetect.controller;

import com.frauddetect.kafka.TransactionProducer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link SimulationController}.
 * Uses Mockito to isolate the controller from the Kafka-backed TransactionProducer.
 */
@ExtendWith(MockitoExtension.class)
class SimulationControllerTest {

    @Mock
    private TransactionProducer producer;

    private SimulationController controller;

    @BeforeEach
    void setUp() {
        controller = new SimulationController(producer);
    }

    /**
     * Verify that calling simulateTransactions delegates to producer.generateAndSend.
     */
    @Test
    void testSimulateTransactionsCallsProducer() {
        when(producer.generateAndSend(anyInt()))
                .thenReturn(List.of("SIM-aaa", "SIM-bbb", "SIM-ccc"));

        controller.simulateTransactions(3);

        verify(producer).generateAndSend(3);
    }

    /**
     * When the producer returns 50 IDs, the response body should contain count=50.
     */
    @Test
    void testSimulateTransactionsReturnsCount() {
        List<String> fiftyIds = IntStream.rangeClosed(1, 50)
                .mapToObj(i -> "SIM-" + String.format("%04d", i))
                .toList();

        when(producer.generateAndSend(eq(50))).thenReturn(fiftyIds);

        ResponseEntity<Map<String, Object>> response = controller.simulateTransactions(50);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("count")).isEqualTo(50);
    }

    /**
     * The @RequestParam default for count is 100.
     * Calling with count=100 (simulating the default) should invoke producer with 100.
     */
    @Test
    void testDefaultCountIs100() {
        List<String> hundredIds = IntStream.rangeClosed(1, 100)
                .mapToObj(i -> "SIM-" + String.format("%04d", i))
                .toList();

        when(producer.generateAndSend(eq(100))).thenReturn(hundredIds);

        // The default value (100) is resolved by Spring MVC at the framework level.
        // In a unit test we invoke the method directly with the documented default.
        ResponseEntity<Map<String, Object>> response = controller.simulateTransactions(100);

        verify(producer).generateAndSend(100);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("count")).isEqualTo(100);
    }
}

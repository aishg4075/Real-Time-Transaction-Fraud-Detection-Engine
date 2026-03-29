package com.frauddetect.kafka;

import com.frauddetect.dto.TransactionEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class TransactionProducer {

    private static final Logger log = LoggerFactory.getLogger(TransactionProducer.class);

    private final KafkaTemplate<String, TransactionEvent> kafkaTemplate;

    @Value("${fraud.kafka.topic}")
    private String topic;

    private static final String[] MERCHANTS = {
        "MCH001", "MCH002", "MCH003", "MCH004", "MCH005", "MCH006", "MCH007",
        "MCH008", "MCH009", "MCH010", "MCH011", "MCH012", "MCH013", "MCH014",
        "MCH015", "MCH016", "MCH017", "MCH018", "MCH019", "MCH020"
    };

    private static final String[] CHANNELS = {"online", "pos", "atm", "mobile"};
    private static final String[] CARD_TYPES = {"credit", "debit", "prepaid"};
    private static final String[] COUNTRIES = {"USA", "GBR", "IND", "BRA", "NGA", "SGP", "ARE"};
    private static final String[] CITIES = {
        "New York", "London", "Mumbai", "Sao Paulo", "Lagos", "Singapore", "Dubai"
    };

    public TransactionProducer(KafkaTemplate<String, TransactionEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendTransaction(TransactionEvent event) {
        kafkaTemplate.send(topic, event.transactionId(), event);
    }

    public List<String> generateAndSend(int count) {
        List<String> ids = new ArrayList<>();
        Random rng = ThreadLocalRandom.current();

        for (int i = 0; i < count; i++) {
            String txnId = "SIM-" + UUID.randomUUID().toString().substring(0, 8);
            String userRef = "USR" + String.format("%05d", rng.nextInt(2000));
            String merchantId = MERCHANTS[rng.nextInt(MERCHANTS.length)];
            double amount = Math.round(rng.nextDouble() * 500 * 100.0) / 100.0;
            String channel = CHANNELS[rng.nextInt(CHANNELS.length)];
            String cardType = CARD_TYPES[rng.nextInt(CARD_TYPES.length)];
            int countryIdx = rng.nextInt(COUNTRIES.length);
            boolean isIntl = countryIdx > 0;

            TransactionEvent event = new TransactionEvent(
                txnId, userRef, merchantId,
                BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP),
                "USD", COUNTRIES[countryIdx], CITIES[countryIdx],
                null, null, channel, cardType, isIntl, Instant.now()
            );

            sendTransaction(event);
            ids.add(txnId);
        }

        log.info("Published {} simulated transactions to Kafka", count);
        return ids;
    }
}

package com.frauddetect.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionEvent(
    String transactionId,
    String userRef,
    String merchantId,
    BigDecimal amount,
    String currency,
    String country,
    String city,
    Double latitude,
    Double longitude,
    String channel,
    String cardType,
    boolean isInternational,
    Instant timestamp
) {}

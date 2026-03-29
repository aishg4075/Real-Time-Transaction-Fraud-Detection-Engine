package com.frauddetect.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AlertResponse(
    UUID id,
    UUID transactionId,
    String riskLevel,
    BigDecimal riskScore,
    String status,
    BigDecimal amount,
    String merchantName,
    String userRef,
    Integer priorityRank,
    UUID assignedTo,
    Instant createdAt
) {}

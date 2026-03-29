package com.frauddetect.dto;

import com.frauddetect.model.Transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record AlertDetailResponse(
    UUID id,
    String riskLevel,
    BigDecimal riskScore,
    BigDecimal mlScore,
    String status,
    List<String> ruleFlags,
    Map<String, Object> featureSummary,
    String contextSummary,
    Integer priorityRank,
    UUID assignedTo,
    Instant reviewedAt,
    Instant createdAt,
    TransactionInfo transaction
) {
    public record TransactionInfo(
        String transactionId,
        String userRef,
        String merchantId,
        BigDecimal amount,
        String currency,
        String country,
        String city,
        String channel,
        String cardType,
        boolean isInternational,
        Instant timestamp
    ) {
        public static TransactionInfo from(Transaction t) {
            return new TransactionInfo(
                t.transactionId(), t.userRef(), t.merchantId(), t.amount(),
                t.currency(), t.country(), t.city(), t.channel(), t.cardType(),
                t.isInternational(), t.timestamp()
            );
        }
    }
}

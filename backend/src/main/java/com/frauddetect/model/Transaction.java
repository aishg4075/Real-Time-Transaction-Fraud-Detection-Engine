package com.frauddetect.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Table("transactions")
public record Transaction(
    @Id UUID id,
    @Column("transaction_id") String transactionId,
    @Column("user_ref") String userRef,
    @Column("merchant_id") String merchantId,
    BigDecimal amount,
    String currency,
    String country,
    String city,
    BigDecimal latitude,
    BigDecimal longitude,
    String channel,
    @Column("card_type") String cardType,
    @Column("is_international") boolean isInternational,
    Instant timestamp,
    @Column("created_at") Instant createdAt
) {
    public Transaction withId(UUID id) {
        return new Transaction(id, transactionId, userRef, merchantId, amount, currency,
            country, city, latitude, longitude, channel, cardType, isInternational, timestamp, createdAt);
    }
}

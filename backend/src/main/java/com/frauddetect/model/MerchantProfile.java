package com.frauddetect.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Table("merchants")
public record MerchantProfile(
    @Id UUID id,
    @Column("merchant_id") String merchantId,
    String name,
    String category,
    String country,
    String city,
    @Column("avg_transaction") BigDecimal avgTransaction,
    @Column("total_transactions") long totalTransactions,
    @Column("fraud_rate") BigDecimal fraudRate,
    @Column("created_at") Instant createdAt,
    @Column("updated_at") Instant updatedAt
) {}

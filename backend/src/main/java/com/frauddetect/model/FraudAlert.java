package com.frauddetect.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Table("fraud_alerts")
public record FraudAlert(
    @Id UUID id,
    @Column("transaction_id") UUID transactionId,
    @Column("risk_level") String riskLevel,
    @Column("risk_score") BigDecimal riskScore,
    @Column("ml_score") BigDecimal mlScore,
    @Column("rule_flags") String ruleFlags,
    @Column("feature_summary") String featureSummary,
    @Column("context_summary") String contextSummary,
    String status,
    @Column("assigned_to") UUID assignedTo,
    @Column("reviewed_at") Instant reviewedAt,
    @Column("reviewed_by") UUID reviewedBy,
    @Column("priority_rank") Integer priorityRank,
    @Column("created_at") Instant createdAt,
    @Column("updated_at") Instant updatedAt
) {}

package com.frauddetect.repository;

import com.frauddetect.model.FraudAlert;
import org.springframework.data.jdbc.repository.query.Modifying;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface AlertRepository extends CrudRepository<FraudAlert, UUID> {

    @Query("SELECT * FROM fraud_alerts ORDER BY priority_rank ASC NULLS LAST, created_at DESC LIMIT :limit OFFSET :offset")
    List<FraudAlert> findAllPaged(@Param("limit") int limit, @Param("offset") int offset);

    @Query("SELECT * FROM fraud_alerts WHERE status = :status ORDER BY priority_rank ASC NULLS LAST, created_at DESC LIMIT :limit OFFSET :offset")
    List<FraudAlert> findByStatus(@Param("status") String status, @Param("limit") int limit, @Param("offset") int offset);

    @Query("SELECT * FROM fraud_alerts WHERE risk_level = :riskLevel ORDER BY priority_rank ASC NULLS LAST, created_at DESC LIMIT :limit OFFSET :offset")
    List<FraudAlert> findByRiskLevel(@Param("riskLevel") String riskLevel, @Param("limit") int limit, @Param("offset") int offset);

    @Query("SELECT * FROM fraud_alerts ORDER BY created_at DESC LIMIT :limit")
    List<FraudAlert> findRecent(@Param("limit") int limit);

    @Query("SELECT COUNT(*) FROM fraud_alerts")
    long countAll();

    @Query("SELECT COUNT(*) FROM fraud_alerts WHERE status = :status")
    long countByStatus(@Param("status") String status);

    @Query("SELECT COUNT(*) FROM fraud_alerts WHERE risk_level = :riskLevel")
    long countByRiskLevel(@Param("riskLevel") String riskLevel);

    @Query("SELECT COUNT(*) FROM fraud_alerts WHERE created_at > :since")
    long countSince(@Param("since") Instant since);

    @Modifying
    @Query("UPDATE fraud_alerts SET status = :status, updated_at = NOW() WHERE id = :id")
    void updateStatus(@Param("id") UUID id, @Param("status") String status);

    @Modifying
    @Query("UPDATE fraud_alerts SET assigned_to = :assignedTo, updated_at = NOW() WHERE id = :id")
    void assignTo(@Param("id") UUID id, @Param("assignedTo") UUID assignedTo);
}

package com.frauddetect.repository;

import com.frauddetect.model.Transaction;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionRepository extends CrudRepository<Transaction, UUID> {

    Optional<Transaction> findByTransactionId(String transactionId);

    @Query("SELECT * FROM transactions WHERE user_ref = :userRef ORDER BY timestamp DESC LIMIT :limit")
    List<Transaction> findRecentByUserRef(@Param("userRef") String userRef, @Param("limit") int limit);

    @Query("SELECT * FROM transactions WHERE user_ref = :userRef AND timestamp > :since ORDER BY timestamp DESC")
    List<Transaction> findByUserRefSince(@Param("userRef") String userRef, @Param("since") Instant since);

    @Query("SELECT COUNT(*) FROM transactions WHERE timestamp > :since")
    long countSince(@Param("since") Instant since);

    @Query("SELECT * FROM transactions WHERE merchant_id = :merchantId ORDER BY timestamp DESC LIMIT :limit")
    List<Transaction> findRecentByMerchantId(@Param("merchantId") String merchantId, @Param("limit") int limit);
}

package com.frauddetect.feature;

import com.frauddetect.model.MerchantProfile;
import com.frauddetect.model.Transaction;
import com.frauddetect.model.TransactionFeatures;
import com.frauddetect.repository.TransactionRepository;
import com.frauddetect.service.MerchantService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Orchestrates the full feature extraction pipeline for a transaction.
 * <p>
 * Fetches required context data (user history, merchant profile), computes user
 * statistics, delegates to the four sub-extractors, and returns a fully populated
 * {@link TransactionFeatures} instance with all 42 features.
 */
@Component
public class FeatureExtractor {

    /** Maximum number of recent user transactions to fetch for feature computation. */
    private static final int MAX_RECENT_TRANSACTIONS = 500;

    /** Lookback period for user history. */
    private static final Duration HISTORY_LOOKBACK = Duration.ofDays(30);

    private final TransactionRepository transactionRepository;
    private final MerchantService merchantService;

    public FeatureExtractor(TransactionRepository transactionRepository,
                            MerchantService merchantService) {
        this.transactionRepository = transactionRepository;
        this.merchantService = merchantService;
    }

    /**
     * Extracts all 42 features for the given transaction.
     *
     * @param txn the transaction to extract features for
     * @return a populated TransactionFeatures instance
     */
    public TransactionFeatures extract(Transaction txn) {
        TransactionFeatures features = new TransactionFeatures();

        // 1. Fetch user's recent transactions
        List<Transaction> recentTransactions = fetchRecentTransactions(txn.userRef());

        // 2. Fetch merchant profile
        MerchantProfile merchantProfile = null;
        if (txn.merchantId() != null) {
            merchantProfile = merchantService.getMerchantProfile(txn.merchantId()).orElse(null);
        }

        // 3. Compute user spending statistics from history
        Map<String, Double> userStats = computeUserStats(recentTransactions, txn.timestamp());

        // 4. Run all sub-extractors
        new TemporalFeatures(recentTransactions).extract(txn, features);
        new BehavioralFeatures(userStats, recentTransactions).extract(txn, features);
        new MerchantFeatures(merchantProfile).extract(txn, features);
        new GeoFeatures(recentTransactions).extract(txn, features);

        return features;
    }

    /**
     * Fetches the user's recent transactions for feature computation.
     * Tries the time-bounded query first, falls back to a limited recent query.
     */
    private List<Transaction> fetchRecentTransactions(String userRef) {
        if (userRef == null) {
            return List.of();
        }
        try {
            Instant since = Instant.now().minus(HISTORY_LOOKBACK);
            List<Transaction> transactions = transactionRepository.findByUserRefSince(userRef, since);
            if (transactions != null && !transactions.isEmpty()) {
                return transactions;
            }
        } catch (Exception e) {
            // Fall through to secondary query
        }

        try {
            List<Transaction> transactions = transactionRepository.findRecentByUserRef(
                    userRef, MAX_RECENT_TRANSACTIONS);
            return transactions != null ? transactions : List.of();
        } catch (Exception e) {
            return List.of();
        }
    }

    /**
     * Computes user spending statistics (mean, std, median, max) from the transaction history.
     * Only considers transactions that occurred before the given timestamp.
     *
     * @param transactions  the user's transaction history
     * @param currentTimestamp  the current transaction's timestamp (only prior txns are used)
     * @return a map with keys "mean", "std", "median", "max"
     */
    static Map<String, Double> computeUserStats(List<Transaction> transactions, Instant currentTimestamp) {
        Map<String, Double> stats = new HashMap<>();

        // Filter to prior transactions and extract amounts
        List<Double> amounts = new ArrayList<>();
        for (Transaction t : transactions) {
            if (t.timestamp().isBefore(currentTimestamp) && t.amount() != null) {
                amounts.add(t.amount().doubleValue());
            }
        }

        if (amounts.isEmpty()) {
            stats.put("mean", 0.0);
            stats.put("std", 1.0);
            stats.put("median", 0.0);
            stats.put("max", 0.0);
            return stats;
        }

        // Mean
        double sum = 0.0;
        for (double a : amounts) {
            sum += a;
        }
        double mean = sum / amounts.size();
        stats.put("mean", mean);

        // Standard deviation (population)
        double varianceSum = 0.0;
        for (double a : amounts) {
            varianceSum += (a - mean) * (a - mean);
        }
        double std = Math.sqrt(varianceSum / amounts.size());
        stats.put("std", std > 0 ? std : 1.0); // avoid division by zero downstream

        // Max
        double max = Double.MIN_VALUE;
        for (double a : amounts) {
            if (a > max) {
                max = a;
            }
        }
        stats.put("max", max);

        // Median
        List<Double> sorted = new ArrayList<>(amounts);
        Collections.sort(sorted);
        int n = sorted.size();
        double median;
        if (n % 2 == 0) {
            median = (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2.0;
        } else {
            median = sorted.get(n / 2);
        }
        stats.put("median", median);

        return stats;
    }
}

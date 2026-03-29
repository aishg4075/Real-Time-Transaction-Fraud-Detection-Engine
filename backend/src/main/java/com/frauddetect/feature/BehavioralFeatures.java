package com.frauddetect.feature;

import com.frauddetect.model.Transaction;
import com.frauddetect.model.TransactionFeatures;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Computes 14 behavioral features (#13-26) from a transaction, user statistics,
 * and recent transaction history.
 *
 * Features: amount_zscore, amount_vs_median, amount_vs_max, is_round_amount,
 * is_high_value, unique_merchants_24h, unique_merchants_7d, new_merchant,
 * channel_frequency, unusual_channel, card_type_match, category_frequency,
 * unusual_category, velocity_spike.
 */
public class BehavioralFeatures {

    private static final double HIGH_VALUE_THRESHOLD = 5000.0;
    private static final double UNUSUAL_FREQUENCY_THRESHOLD = 0.05;
    private static final double VELOCITY_SPIKE_MULTIPLIER = 3.0;

    private final Map<String, Double> userStats;
    private final List<Transaction> recentTransactions;

    /**
     * @param userStats           user spending statistics with keys "mean", "std", "median", "max"
     * @param recentTransactions  the user's recent transactions, ordered newest-first
     */
    public BehavioralFeatures(Map<String, Double> userStats, List<Transaction> recentTransactions) {
        this.userStats = userStats != null ? userStats : Map.of();
        this.recentTransactions = recentTransactions != null ? recentTransactions : List.of();
    }

    /**
     * Extracts behavioral features from the given transaction and populates the feature vector.
     */
    public void extract(Transaction txn, TransactionFeatures features) {
        double amount = txn.amount().doubleValue();
        Instant ts = txn.timestamp();

        double mean = userStats.getOrDefault("mean", 0.0);
        double std = userStats.getOrDefault("std", 1.0);
        double median = userStats.getOrDefault("median", 0.0);
        double max = userStats.getOrDefault("max", 0.0);

        // Filter to prior transactions only
        List<Transaction> prior = recentTransactions.stream()
                .filter(t -> t.timestamp().isBefore(ts))
                .toList();

        // 13. amount_zscore: (amount - mean) / std
        double zscore = std > 0 ? (amount - mean) / std : 0.0;
        features.set("amount_zscore", zscore);

        // 14. amount_vs_median: ratio of amount to median
        features.set("amount_vs_median", median > 0 ? amount / median : 0.0);

        // 15. amount_vs_max: ratio of amount to max
        features.set("amount_vs_max", max > 0 ? amount / max : 0.0);

        // 16. is_round_amount: amount is a multiple of 50 (or ends in .00 with integer divisible by 50)
        boolean isRound = isRoundAmount(txn.amount());
        features.set("is_round_amount", isRound ? 1.0 : 0.0);

        // 17. is_high_value
        features.set("is_high_value", amount >= HIGH_VALUE_THRESHOLD ? 1.0 : 0.0);

        // Time boundaries
        Instant twentyFourHoursAgo = ts.minus(Duration.ofHours(24));
        Instant sevenDaysAgo = ts.minus(Duration.ofDays(7));

        // 18-19. unique_merchants_24h, unique_merchants_7d
        Set<String> merchants24h = new HashSet<>();
        Set<String> merchants7d = new HashSet<>();

        // Collect channel and category frequencies from prior 7-day window
        Map<String, Integer> channelCounts = new java.util.HashMap<>();
        Map<String, Integer> categoryCounts = new java.util.HashMap<>();
        Map<String, Integer> cardTypeCounts = new java.util.HashMap<>();
        int total7d = 0;

        for (Transaction t : prior) {
            Instant tTs = t.timestamp();
            if (!tTs.isBefore(sevenDaysAgo)) {
                total7d++;
                merchants7d.add(t.merchantId());

                String ch = t.channel() != null ? t.channel() : "unknown";
                channelCounts.merge(ch, 1, Integer::sum);

                // We don't have category on Transaction, so we track merchantId as proxy
                String cat = t.merchantId() != null ? t.merchantId() : "unknown";
                categoryCounts.merge(cat, 1, Integer::sum);

                String ct = t.cardType() != null ? t.cardType() : "unknown";
                cardTypeCounts.merge(ct, 1, Integer::sum);

                if (!tTs.isBefore(twentyFourHoursAgo)) {
                    merchants24h.add(t.merchantId());
                }
            }
        }

        features.set("unique_merchants_24h", merchants24h.size());
        features.set("unique_merchants_7d", merchants7d.size());

        // 20. new_merchant: merchant not seen in prior history
        boolean newMerchant = prior.stream()
                .noneMatch(t -> txn.merchantId() != null && txn.merchantId().equals(t.merchantId()));
        features.set("new_merchant", newMerchant ? 1.0 : 0.0);

        // 21. channel_frequency: how often this channel appears in 7d history (0-1)
        String txnChannel = txn.channel() != null ? txn.channel() : "unknown";
        double channelFreq = total7d > 0
                ? (double) channelCounts.getOrDefault(txnChannel, 0) / total7d
                : 0.0;
        features.set("channel_frequency", channelFreq);

        // 22. unusual_channel: channel frequency below threshold
        features.set("unusual_channel", channelFreq < UNUSUAL_FREQUENCY_THRESHOLD ? 1.0 : 0.0);

        // 23. card_type_match: does the card type match the most frequently used card type?
        String txnCardType = txn.cardType() != null ? txn.cardType() : "unknown";
        String mostFrequentCardType = cardTypeCounts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("");
        features.set("card_type_match", txnCardType.equals(mostFrequentCardType) ? 1.0 : 0.0);

        // 24. category_frequency: using merchantId as category proxy (frequency in 7d)
        String txnMerchant = txn.merchantId() != null ? txn.merchantId() : "unknown";
        double catFreq = total7d > 0
                ? (double) categoryCounts.getOrDefault(txnMerchant, 0) / total7d
                : 0.0;
        features.set("category_frequency", catFreq);

        // 25. unusual_category: category frequency below threshold
        features.set("unusual_category", catFreq < UNUSUAL_FREQUENCY_THRESHOLD ? 1.0 : 0.0);

        // 26. velocity_spike: current 1h count / average 1h count over 7d > multiplier
        Instant oneHourAgo = ts.minus(Duration.ofHours(1));
        long count1h = prior.stream()
                .filter(t -> !t.timestamp().isBefore(oneHourAgo))
                .count();

        // Average hourly rate over the 7d window (total7d / (7*24))
        double avgHourlyRate = total7d / (7.0 * 24.0);
        double spike = avgHourlyRate > 0 ? (count1h + 1) / avgHourlyRate : 0.0;
        features.set("velocity_spike", spike > VELOCITY_SPIKE_MULTIPLIER ? 1.0 : 0.0);
    }

    /**
     * Returns true if the amount is a "round" number: a whole number that is a multiple of 50,
     * or any whole-dollar amount ending in 00 (e.g., 100, 200, 500, 1000).
     */
    private boolean isRoundAmount(BigDecimal amount) {
        // Check if the amount has no fractional cents
        BigDecimal stripped = amount.setScale(0, RoundingMode.HALF_UP);
        if (amount.compareTo(stripped) != 0) {
            return false;
        }
        // Check divisible by 50
        return stripped.remainder(BigDecimal.valueOf(50)).compareTo(BigDecimal.ZERO) == 0;
    }
}

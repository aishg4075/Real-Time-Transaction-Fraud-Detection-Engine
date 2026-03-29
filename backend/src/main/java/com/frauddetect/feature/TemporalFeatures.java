package com.frauddetect.feature;

import com.frauddetect.model.Transaction;
import com.frauddetect.model.TransactionFeatures;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

/**
 * Computes 12 temporal features (#1-12) from a transaction and the user's recent history.
 *
 * Features: hour_of_day, day_of_week, is_weekend, is_night, minutes_since_last_txn,
 * txn_count_last_1h, txn_count_last_24h, txn_count_last_7d, amount_sum_last_1h,
 * amount_sum_last_24h, amount_sum_last_7d, is_first_txn.
 */
public class TemporalFeatures {

    private final List<Transaction> recentTransactions;

    /**
     * @param recentTransactions the user's recent transactions, ordered newest-first
     */
    public TemporalFeatures(List<Transaction> recentTransactions) {
        this.recentTransactions = recentTransactions != null ? recentTransactions : List.of();
    }

    /**
     * Extracts temporal features from the given transaction and populates the feature vector.
     */
    public void extract(Transaction txn, TransactionFeatures features) {
        Instant ts = txn.timestamp();
        ZonedDateTime zdt = ts.atZone(ZoneOffset.UTC);

        // 1. hour_of_day (0-23)
        features.set("hour_of_day", zdt.getHour());

        // 2. day_of_week (1=Monday .. 7=Sunday)
        int dow = zdt.getDayOfWeek().getValue();
        features.set("day_of_week", dow);

        // 3. is_weekend (Saturday=6 or Sunday=7)
        features.set("is_weekend", (dow == 6 || dow == 7) ? 1.0 : 0.0);

        // 4. is_night (22:00-04:59 inclusive, i.e. hour >= 22 or hour < 5)
        int hour = zdt.getHour();
        features.set("is_night", (hour >= 22 || hour < 5) ? 1.0 : 0.0);

        // Filter history to only transactions strictly before the current one
        List<Transaction> prior = recentTransactions.stream()
                .filter(t -> t.timestamp().isBefore(ts))
                .toList();

        boolean isFirst = prior.isEmpty();
        features.set("is_first_txn", isFirst ? 1.0 : 0.0);

        // 5. minutes_since_last_txn
        if (isFirst) {
            features.set("minutes_since_last_txn", -1.0);
        } else {
            Instant lastTs = prior.get(0).timestamp(); // newest-first ordering
            long minutes = Duration.between(lastTs, ts).toMinutes();
            features.set("minutes_since_last_txn", minutes);
        }

        // Time boundaries
        Instant oneHourAgo = ts.minus(Duration.ofHours(1));
        Instant twentyFourHoursAgo = ts.minus(Duration.ofHours(24));
        Instant sevenDaysAgo = ts.minus(Duration.ofDays(7));

        // Counts and sums
        long count1h = 0;
        long count24h = 0;
        long count7d = 0;
        BigDecimal sum1h = BigDecimal.ZERO;
        BigDecimal sum24h = BigDecimal.ZERO;
        BigDecimal sum7d = BigDecimal.ZERO;

        for (Transaction t : prior) {
            Instant tTs = t.timestamp();
            if (!tTs.isBefore(sevenDaysAgo)) {
                count7d++;
                sum7d = sum7d.add(t.amount());
                if (!tTs.isBefore(twentyFourHoursAgo)) {
                    count24h++;
                    sum24h = sum24h.add(t.amount());
                    if (!tTs.isBefore(oneHourAgo)) {
                        count1h++;
                        sum1h = sum1h.add(t.amount());
                    }
                }
            }
        }

        // 6-8. Transaction counts
        features.set("txn_count_last_1h", count1h);
        features.set("txn_count_last_24h", count24h);
        features.set("txn_count_last_7d", count7d);

        // 9-11. Amount sums
        features.set("amount_sum_last_1h", sum1h.doubleValue());
        features.set("amount_sum_last_24h", sum24h.doubleValue());
        features.set("amount_sum_last_7d", sum7d.doubleValue());
    }
}

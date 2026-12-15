package com.mycompany.agrimatch.matching;

import com.mycompany.agrimatch.model.AvailableBatch;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/** Applies configurable clearance discounts: the closer to expiry, the bigger the discount. */
public final class ClearancePricer {

    /** "A batch with maxDaysLeft days or fewer left gets discountPct percent off." */
    public record Rule(int maxDaysLeft, double discountPct) {}

    private ClearancePricer() {}

    /** Price per kg after clearance. The tightest rule that applies wins (smallest maxDaysLeft). */
    public static double price(double basePrice, int daysLeft, List<Rule> rules) {
        Rule best = null;
        for (Rule r : rules) {
            if (daysLeft <= r.maxDaysLeft() && (best == null || r.maxDaysLeft() < best.maxDaysLeft())) best = r;
        }
        if (best == null) return basePrice;
        return BigDecimal.valueOf(basePrice)
                .multiply(BigDecimal.valueOf(100 - best.discountPct()))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    /** Same batches, with pricePerKg replaced by the clearance price. */
    public static List<AvailableBatch> apply(List<AvailableBatch> batches, List<Rule> rules) {
        List<AvailableBatch> out = new ArrayList<>(batches.size());
        for (AvailableBatch b : batches) {
            out.add(new AvailableBatch(b.batchId(), b.farmerId(), b.cropId(), b.cropName(),
                    price(b.pricePerKg(), b.daysLeft(), rules), b.harvestDate(), b.expiryDate(),
                    b.daysLeft(), b.remainingQty()));
        }
        return out;
    }
}
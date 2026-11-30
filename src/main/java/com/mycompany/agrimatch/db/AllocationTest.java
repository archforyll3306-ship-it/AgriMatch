package com.mycompany.agrimatch.db;

import com.mycompany.agrimatch.matching.Allocator;
import java.util.List;

/** Reads your real database and PRINTS the plan. It does not reserve anything. */
public class AllocationTest {
    public static void main(String[] args) throws Exception {
        List<Allocator.Assignment> plan = AllocationService.plan();
        if (plan.isEmpty()) System.out.println("Nothing to allocate (no open requests, or no matching batches).");
        for (Allocator.Assignment a : plan) {
            System.out.printf("request #%d (%s) <- batch #%d | %.0f kg | P%.2f/kg | %s km | score %.4f%n",
                    a.request().id(), a.request().cropName(), a.match().batch().batchId(), a.qty(),
                    a.match().batch().pricePerKg(),
                    a.match().distanceKm() == null ? "?" : String.format("%.1f", a.match().distanceKm()),
                    a.match().total());
        }
    }
}
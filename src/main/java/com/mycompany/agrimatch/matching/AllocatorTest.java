package com.mycompany.agrimatch.matching;

import com.mycompany.agrimatch.model.*;
import java.time.LocalDate;
import java.util.*;

/** No database needed: three buyers compete for the same tomatoes. */
public class AllocatorTest {
    public static void main(String[] args) {
        Map<Integer, Buyer> buyers = Map.of(
                1, new Buyer(1, "Buyer One",   "0", "Matina",   7.06, 125.57),
                2, new Buyer(2, "Buyer Two",   "1", "Buhangin", 7.10, 125.57),
                3, new Buyer(3, "Buyer Three", "2", "Bangkal",  7.05, 125.55));
        Map<Integer, Farmer> farmers = Map.of(
                1, new Farmer(1, "Farmer One",   "0", "Calinan", 7.19,  125.455),
                2, new Farmer(2, "Farmer Two",   "1", "Tugbok",  7.11,  125.50),
                3, new Farmer(3, "Farmer Three", "2", "Toril",   7.015, 125.495));

        LocalDate t = LocalDate.now();
        List<AvailableBatch> batches = List.of(
                new AvailableBatch(7, 1, 1, "Tomato", 45.0, t.minusDays(5), t.plusDays(2), 2, 100.0),
                new AvailableBatch(8, 2, 1, "Tomato", 48.0, t.minusDays(1), t.plusDays(6), 6,  90.0),
                new AvailableBatch(9, 3, 1, "Tomato", 42.0, t.minusDays(3), t.plusDays(4), 4,  60.0));

        // three requests, all for tomatoes: 50 + 80 + 70 = 200 kg wanted, 250 kg exist
        List<BuyerRequest> requests = List.of(
                new BuyerRequest(1, 1, 1, "Tomato", 50.0, 50.0, "OPEN"),
                new BuyerRequest(4, 3, 1, "Tomato", 80.0, 50.0, "OPEN"),
                new BuyerRequest(5, 2, 1, "Tomato", 70.0, 50.0, "OPEN"));
        Map<Integer, Double> needed = new HashMap<>();
        for (BuyerRequest r : requests) needed.put(r.id(), r.quantity());

        System.out.println("--- Without the allocator: each request takes its own top match ---");
        Map<Integer, Double> naive = new TreeMap<>();
        for (BuyerRequest r : requests) {
            MatchResult top = Matcher.rank(r, buyers.get(r.buyerId()), batches, farmers).get(0);
            naive.merge(top.batch().batchId(), Math.min(r.quantity(), top.batch().remainingQty()), Double::sum);
        }
        for (var e : naive.entrySet()) {
            double have = batches.stream().filter(b -> b.batchId() == e.getKey()).findFirst().get().remainingQty();
            System.out.printf("batch %d: promised %.0f kg but only %.0f kg exist%s%n", e.getKey(), e.getValue(), have,
                    e.getValue() > have ? "   <-- OVERBOOKED" : "");
        }

        System.out.println("--- With the allocator ---");
        Map<Integer, Double> used = new TreeMap<>();
        Map<Integer, Double> got = new TreeMap<>();
        for (Allocator.Assignment a : Allocator.allocate(requests, buyers, batches, farmers, needed)) {
            System.out.printf("request %d <- batch %d | %.0f kg | score %.4f%n",
                    a.request().id(), a.match().batch().batchId(), a.qty(), a.match().total());
            used.merge(a.match().batch().batchId(), a.qty(), Double::sum);
            got.merge(a.request().id(), a.qty(), Double::sum);
        }
        System.out.println("kg used per batch   : " + used);
        System.out.println("kg given per request: " + got);
    }
}
package com.mycompany.agrimatch.matching;

import com.mycompany.agrimatch.model.*;
import java.util.*;

/**
 * Plans several requests at once. Matcher.rank() looks at one request alone, so two buyers
 * could both be told "take batch 7" even though batch 7 cannot feed both. The Allocator
 * hands out kg best-score-first (a greedy algorithm) and keeps track of what is left.
 */
public final class Allocator {

    private static final double EPS = 0.001;   // tolerance for decimal kg

    private Allocator() {}

    /** One line of the plan: give qty kg of this batch to this request. */
    public record Assignment(BuyerRequest request, MatchResult match, double qty) {}

    /** A possible pairing of one request with one batch, waiting in the heap. */
    private record Candidate(BuyerRequest request, MatchResult match) {}

    /**
     * @param needed kg each request still needs (request id -> kg); requests missing here need 0
     * @return assignments in the order they were made, best score first
     */
    public static List<Assignment> allocate(List<BuyerRequest> requests, Map<Integer, Buyer> buyers,
                                            List<AvailableBatch> batches, Map<Integer, Farmer> farmers,
                                            Map<Integer, Double> needed) {

        // 1. Every valid (request, batch) pair goes into a max-heap ordered by score.
        //    Ties: fewer days left first, then lower ids, so the plan is the same every run.
        PriorityQueue<Candidate> heap = new PriorityQueue<>(
                Comparator.comparingDouble((Candidate c) -> c.match().total()).reversed()
                        .thenComparingInt(c -> c.match().batch().daysLeft())
                        .thenComparingInt(c -> c.request().id())
                        .thenComparingInt(c -> c.match().batch().batchId()));

        for (BuyerRequest r : requests) {
            Buyer buyer = buyers.get(r.buyerId());
            if (buyer == null) continue;
            for (MatchResult m : Matcher.rank(r, buyer, batches, farmers)) {
                heap.add(new Candidate(r, m));          // Matcher already applied the filters
            }
        }

        // 2. How many kg are still free on each side.
        Map<Integer, Double> batchLeft = new HashMap<>();
        for (AvailableBatch b : batches) batchLeft.put(b.batchId(), b.remainingQty());
        Map<Integer, Double> requestLeft = new HashMap<>(needed);

        // 3. Take the best pair, give as many kg as both sides allow, repeat.
        List<Assignment> plan = new ArrayList<>();
        while (!heap.isEmpty()) {
            Candidate c = heap.poll();
            int rid = c.request().id();
            int bid = c.match().batch().batchId();

            double qty = Math.min(requestLeft.getOrDefault(rid, 0.0), batchLeft.getOrDefault(bid, 0.0));
            if (qty < EPS) continue;                    // request already full, or batch already empty

            plan.add(new Assignment(c.request(), c.match(), qty));
            requestLeft.merge(rid, -qty, Double::sum);
            batchLeft.merge(bid, -qty, Double::sum);
        }
        return plan;
    }
}
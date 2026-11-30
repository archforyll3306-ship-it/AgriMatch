package com.mycompany.agrimatch.matching;

import com.mycompany.agrimatch.model.*;
import java.time.LocalDate;
import java.util.*;

/** No database needed. Covers test cases M6 (equal scores) and M7 (missing coordinates). */
public class MatcherEdgeTest {
    public static void main(String[] args) {
        LocalDate t = LocalDate.now();
        BuyerRequest req = new BuyerRequest(1, 1, 1, "Tomato", 50.0, 50.0, "OPEN");
        Buyer buyer = new Buyer(1, "Buyer One", "0", "Matina", 7.06, 125.57);

        // ---- M6: two batches that score exactly the same (same farmer, same days left, same price) ----
        Map<Integer, Farmer> farmers = Map.of(1, new Farmer(1, "Farmer One", "0", "Calinan", 7.19, 125.455));
        List<AvailableBatch> twins = List.of(
                new AvailableBatch(20, 1, 1, "Tomato", 45.0, t.minusDays(5), t.plusDays(2), 2, 100.0),
                new AvailableBatch(21, 1, 1, "Tomato", 45.0, t.minusDays(5), t.plusDays(2), 2, 100.0));
        List<MatchResult> m6 = Matcher.rank(req, buyer, twins, farmers);
        System.out.println("M6 equal scores : " + m6.size() + " results, scores "
                + String.format("%.4f", m6.get(0).total()) + " and " + String.format("%.4f", m6.get(1).total())
                + ", order " + m6.get(0).batch().batchId() + ", " + m6.get(1).batch().batchId()
                + (m6.get(0).total() == m6.get(1).total() ? "  (tied, no crash)" : "  PROBLEM - not tied"));

        // ---- M7: the farmer has no coordinates ----
        Map<Integer, Farmer> noCoords = Map.of(1, new Farmer(1, "Farmer One", "0", "Unknown", null, null));
        List<AvailableBatch> one = List.of(
                new AvailableBatch(20, 1, 1, "Tomato", 45.0, t.minusDays(5), t.plusDays(2), 2, 100.0));
        List<MatchResult> m7 = Matcher.rank(req, buyer, one, noCoords);
        MatchResult r = m7.get(0);
        System.out.println("M7 no coordinates: still ranked = " + (m7.size() == 1)
                + ", distance = " + r.distanceKm() + ", distance score = " + r.distanceScore()
                + ", total = " + String.format("%.4f", r.total()));
        System.out.println("   expected total = 0.5*urgency + 0.3*0 + 0.2*price = "
                + String.format("%.4f", 0.5 * r.urgency() + 0.2 * r.priceScore()));
    }
}
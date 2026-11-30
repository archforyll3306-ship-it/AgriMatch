package com.mycompany.agrimatch.db;

import com.mycompany.agrimatch.matching.Allocator;
import com.mycompany.agrimatch.model.*;
import java.sql.SQLException;
import java.util.*;

/** Builds a plan for ALL open requests at once. It only reads; nothing is reserved until you apply it. */
public final class AllocationService {

    private AllocationService() {}

    /** The proposed plan, best score first. Coordinator only. */
    public static List<Allocator.Assignment> plan() throws SQLException {
        Access.requireStaff();

        List<BuyerRequest> requests = Repository.openRequests();

        Map<Integer, Buyer> buyers = new HashMap<>();
        for (Buyer b : Repository.buyers()) buyers.put(b.id(), b);
        Map<Integer, Farmer> farmers = new HashMap<>();
        for (Farmer f : Repository.farmers()) farmers.put(f.id(), f);

        // kg each request still needs = asked - already reserved
        Map<Integer, Double> needed = new HashMap<>();
        for (BuyerRequest r : requests)
            needed.put(r.id(), Math.max(0, r.quantity() - Repository.reservedForRequest(r.id())));

        return Allocator.allocate(requests, buyers, Repository.availableBatches(), farmers, needed);
    }

    /**
     * Turns the plan into real reservations, one at a time. Each reserve() is its own safe transaction,
     * so if one line fails (someone else took the kg first) the rest still go through.
     * Returns the messages of the lines that failed (empty = everything was reserved).
     */
    public static List<String> apply(List<Allocator.Assignment> plan) throws SQLException {
        Access.requireStaff();
        List<String> failed = new ArrayList<>();
        for (Allocator.Assignment a : plan) {
            try {
                ReservationService.reserve(a.request().id(), a.match().batch().batchId(), a.qty(),
                        a.match().batch().pricePerKg(), a.match().distanceKm(), a.match().total());
            } catch (IllegalStateException e) {
                failed.add("Request #" + a.request().id() + " / batch #" + a.match().batch().batchId()
                        + ": " + e.getMessage());
            }
        }
        return failed;
    }
}
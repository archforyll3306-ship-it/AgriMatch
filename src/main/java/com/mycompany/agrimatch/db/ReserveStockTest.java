package com.mycompany.agrimatch.db;

import com.mycompany.agrimatch.model.AvailableBatch;
import com.mycompany.agrimatch.model.BuyerRequest;
import java.util.List;

/**
 * Replaces ReserveTest and StockTest. Those two always used batch #1, which has since spoiled,
 * so this one picks a real open request and a matching batch from the database each time.
 * It reserves 5 kg, tries to reserve far too much, then cancels, and checks the kg come back.
 */
public class ReserveStockTest {

    static double freeKg(int batchId) throws Exception {
        for (AvailableBatch b : Repository.availableBatches())
            if (b.batchId() == batchId) return b.remainingQty();
        return -1;
    }

    public static void main(String[] args) throws Exception {
        List<BuyerRequest> requests = Repository.openRequests();
        if (requests.isEmpty()) { System.out.println("No open request: add one on the Requests screen first."); return; }

        BuyerRequest req = requests.get(0);
        double needed = req.quantity() - Repository.reservedForRequest(req.id());
        AvailableBatch batch = null;
        for (AvailableBatch b : Repository.availableBatches())
            if (b.cropId() == req.cropId() && b.remainingQty() >= 5) { batch = b; break; }
        if (batch == null) { System.out.println("No batch of " + req.cropName() + " with 5 kg free: add one first."); return; }

        System.out.println("Using request #" + req.id() + " (" + req.cropName() + ", still needs " + needed
                + " kg) and batch #" + batch.batchId());
        double before = freeKg(batch.batchId());
        System.out.println("1. Batch kg free before          : " + before);

        int rid = ReservationService.reserve(req.id(), batch.batchId(), Math.min(5, needed),
                batch.pricePerKg(), null, 0.5);
        System.out.println("2. Reservation #" + rid + " created   : kg free now " + freeKg(batch.batchId()));

        try {
            ReservationService.reserve(req.id(), batch.batchId(), before + 1000, batch.pricePerKg(), null, 0.5);
            System.out.println("PROBLEM - reserving too many kg was allowed!");
        } catch (IllegalStateException e) {
            System.out.println("3. Too many kg rejected (expected): " + e.getMessage());
        }

        StockService.cancel(rid);
        double after = freeKg(batch.batchId());
        System.out.println("4. Reservation cancelled         : kg free " + after
                + (Math.abs(after - before) < 0.001 ? "  (back to the starting amount)" : "  PROBLEM - kg did not come back"));

        try {
            StockService.cancel(rid);
            System.out.println("PROBLEM - cancelling twice was allowed!");
        } catch (IllegalStateException e) {
            System.out.println("5. Second cancel rejected (expected): " + e.getMessage());
        }
    }
}
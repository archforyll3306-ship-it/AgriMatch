package com.mycompany.agrimatch.db;

import java.time.LocalDate;

public class AccessTest {
    static void expectBlocked(String label, Runnable r) {
        try {
            r.run();
            System.out.println("PROBLEM - " + label + " was allowed!");
        } catch (IllegalStateException e) {
            System.out.println("blocked ok - " + label + ": " + e.getMessage());
        }
    }

    public static void main(String[] args) throws Exception {
        AuthService.login("admin", "admin123");
        System.out.println("admin sees " + Repository.batchRows().size() + " batches, "
                + Repository.requestRows().size() + " requests");

        AuthService.login("farmer1", "farmer123");
        System.out.println("farmer1 sees " + Repository.batchRows().size() + " batch(es), "
                + Repository.requestRows().size() + " requests (should be 0)");
        expectBlocked("farmer1 adds a batch for farmer 2", () -> {
            try { BatchService.addBatch(2, 1, 10, 40, LocalDate.now()); } catch (Exception e) { throw wrap(e); }
        });
        expectBlocked("farmer1 marks spoilage", () -> {
            try { StockService.markSpoiled(); } catch (Exception e) { throw wrap(e); }
        });

        AuthService.login("buyer1", "buyer123");
        System.out.println("buyer1 sees " + Repository.requestRows().size() + " request(s), "
                + Repository.batchRows().size() + " batches (should be 0)");
        expectBlocked("buyer1 adds a request for buyer 2", () -> {
            try { RequestService.addRequest(2, 1, 10, 50.0); } catch (Exception e) { throw wrap(e); }
        });
        expectBlocked("buyer1 adds a batch", () -> {
            try { BatchService.addBatch(1, 1, 10, 40, LocalDate.now()); } catch (Exception e) { throw wrap(e); }
        });
        AuthService.logout();
    }

    /** Keeps IllegalStateException as it is; wraps real database errors so the test stops loudly. */
    static RuntimeException wrap(Exception e) {
        return e instanceof IllegalStateException ise ? ise : new RuntimeException(e);
    }
}
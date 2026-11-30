package com.mycompany.agrimatch.db;

import com.mycompany.agrimatch.db.AuthService.User;

/** Who may do what. Every rule about "my own data" lives here, so it is easy to explain and to test. */
public final class Access {
    private Access() {}

    /** Nobody logged in (tests, scripts) is treated like staff; the real app always logs in first. */
    private static boolean staff() {
        User u = AuthService.current();
        return u == null || u.isStaff();
    }

    /** Coordinator-only actions: confirm, complete, cancel, spoilage. */
    public static void requireStaff() {
        if (!staff()) throw new IllegalStateException("Only the coordinator can do this.");
    }
    
    /** Adding a crop: the coordinator or any farmer, but not a buyer. */
    public static void requireStaffOrFarmer() {
        if (staff()) return;
        if (!AuthService.current().isFarmer())
            throw new IllegalStateException("Only farmers and the coordinator can add crops.");
    }
    
    /** Staff may act for any farmer; a farmer only for themselves. */
    public static void requireFarmer(int farmerId) {
        if (staff()) return;
        User u = AuthService.current();
        if (!u.isFarmer() || u.farmerId() == null || u.farmerId() != farmerId)
            throw new IllegalStateException("You can only manage your own batches.");
    }

    /** Staff may act for any buyer; a buyer only for themselves. */
    public static void requireBuyer(int buyerId) {
        if (staff()) return;
        User u = AuthService.current();
        if (!u.isBuyer() || u.buyerId() == null || u.buyerId() != buyerId)
            throw new IllegalStateException("You can only manage your own requests.");
    }

    /** For list queries: the farmer id to filter by, or null when no filter is needed. */
    static Integer farmerScope() {
        User u = AuthService.current();
        return (u != null && u.isFarmer()) ? u.farmerId() : null;
    }

    /** For list queries: the buyer id to filter by, or null when no filter is needed. */
    static Integer buyerScope() {
        User u = AuthService.current();
        return (u != null && u.isBuyer()) ? u.buyerId() : null;
    }
}
package com.mycompany.agrimatch.db;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;

/** Moves a reservation through CONFIRMED and COMPLETED, and records the sale. */
public final class SaleService {

    private SaleService() {}

    /** PENDING -> CONFIRMED. */
    public static void confirm(int reservationId) throws SQLException {
        Access.requireStaff();
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE reservations SET status='CONFIRMED' WHERE reservation_id=? AND status='PENDING'")) {
            ps.setInt(1, reservationId);
            if (ps.executeUpdate() == 0)
                throw new IllegalStateException("Reservation #" + reservationId + " is not PENDING (or does not exist).");
        }
    }

    /** CONFIRMED -> COMPLETED for the full reserved kg. Returns the new transaction_id. */
    public static int complete(int reservationId, double finalPricePerKg) throws SQLException {
        return complete(reservationId, finalPricePerKg, null);
    }

    /**
     * CONFIRMED -> COMPLETED and writes the transaction. actualKg is what the buyer really took; null means the full
     * reserved amount. If it is less than reserved, the reservation is trimmed to the actual kg, so the difference
     * goes back to the batch and the request. It can never be more than reserved (make a new reservation for that).
     */
    public static int complete(int reservationId, double finalPricePerKg, Double actualKg) throws SQLException {
        Access.requireStaff();
        if (finalPricePerKg < 0) throw new IllegalStateException("Price cannot be negative.");
        if (actualKg != null && actualKg <= 0) throw new IllegalStateException("Kilograms sold must be more than zero.");

        try (Connection c = DBConnection.get()) {
            c.setAutoCommit(false);
            try {
                // 1. lock the reservation and read it
                BigDecimal reserved; int batchId, requestId; String status;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT batch_id, request_id, reserved_quantity, status FROM reservations "
                      + "WHERE reservation_id=? FOR UPDATE")) {
                    ps.setInt(1, reservationId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new IllegalStateException("Reservation #" + reservationId + " does not exist.");
                        batchId = rs.getInt("batch_id");
                        requestId = rs.getInt("request_id");
                        reserved = rs.getBigDecimal("reserved_quantity");
                        status = rs.getString("status");
                    }
                }
                if (!status.equals("CONFIRMED"))
                    throw new IllegalStateException("Reservation #" + reservationId + " is " + status + ", not CONFIRMED.");

                // 2. how many kg were really sold (never more than reserved)
                BigDecimal qty = reserved;
                if (actualKg != null) {
                    qty = BigDecimal.valueOf(actualKg).setScale(2, RoundingMode.HALF_UP);
                    if (qty.signum() <= 0)
                        throw new IllegalStateException("Kilograms sold must be more than zero.");
                    if (qty.compareTo(reserved) > 0)
                        throw new IllegalStateException("Only " + reserved + " kg were reserved. Reserve the extra kg separately.");
                }

                // 3. money uses BigDecimal so cents are exact
                BigDecimal price = BigDecimal.valueOf(finalPricePerKg).setScale(2, RoundingMode.HALF_UP);
                BigDecimal total = qty.multiply(price).setScale(2, RoundingMode.HALF_UP);

                // 4. trim the reservation when less was taken; this frees the difference everywhere at once
                if (qty.compareTo(reserved) < 0) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE reservations SET reserved_quantity=? WHERE reservation_id=?")) {
                        ps.setBigDecimal(1, qty);
                        ps.setInt(2, reservationId);
                        ps.executeUpdate();
                    }
                }

                // 5. write the transaction
                int transactionId;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO transactions (reservation_id, quantity_sold, final_price_per_kg, total_amount) "
                      + "VALUES (?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, reservationId);
                    ps.setBigDecimal(2, qty);
                    ps.setBigDecimal(3, price);
                    ps.setBigDecimal(4, total);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) { keys.next(); transactionId = keys.getInt(1); }
                }

                // 6. mark the reservation completed
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE reservations SET status='COMPLETED' WHERE reservation_id=?")) {
                    ps.setInt(1, reservationId);
                    ps.executeUpdate();
                }

                // 7. the request may need more kg again if the buyer took less
                refreshRequestStatus(c, requestId);

                // 8. batch: SOLD when everything is sold; back to LISTED when kg were freed
                BigDecimal batchQty;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT quantity FROM crop_batches WHERE batch_id=? FOR UPDATE")) {
                    ps.setInt(1, batchId);
                    try (ResultSet rs = ps.executeQuery()) { rs.next(); batchQty = rs.getBigDecimal(1); }
                }
                BigDecimal sold = sumReserved(c, batchId, "('COMPLETED')");
                BigDecimal held = sumReserved(c, batchId, "('PENDING','CONFIRMED','COMPLETED')");
                if (sold.compareTo(batchQty) >= 0) {
                    setBatchStatus(c, batchId, "UPDATE crop_batches SET status='SOLD' WHERE batch_id=?");
                } else if (held.compareTo(batchQty) < 0) {
                    setBatchStatus(c, batchId,
                            "UPDATE crop_batches SET status='LISTED' WHERE batch_id=? AND status='RESERVED'");
                }

                c.commit();
                return transactionId;

            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    private static BigDecimal sumReserved(Connection c, int batchId, String statuses) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COALESCE(SUM(reserved_quantity),0) FROM reservations WHERE batch_id=? AND status IN " + statuses)) {
            ps.setInt(1, batchId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getBigDecimal(1); }
        }
    }

    private static void setBatchStatus(Connection c, int batchId, String sql) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) { ps.setInt(1, batchId); ps.executeUpdate(); }
    }

    /** Recalculates OPEN / PARTIALLY_FULFILLED / FULFILLED from what is still reserved. Cancelled requests stay cancelled. */
    private static void refreshRequestStatus(Connection c, int requestId) throws SQLException {
        BigDecimal wanted; String current;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT requested_quantity, status FROM buyer_requests WHERE request_id=? FOR UPDATE")) {
            ps.setInt(1, requestId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); wanted = rs.getBigDecimal(1); current = rs.getString(2); }
        }
        if (current.equals("CANCELLED")) return;
        BigDecimal held;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COALESCE(SUM(reserved_quantity),0) FROM reservations WHERE request_id=? "
              + "AND status IN ('PENDING','CONFIRMED','COMPLETED')")) {
            ps.setInt(1, requestId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); held = rs.getBigDecimal(1); }
        }
        String next = held.signum() == 0 ? "OPEN" : (held.compareTo(wanted) < 0 ? "PARTIALLY_FULFILLED" : "FULFILLED");
        try (PreparedStatement ps = c.prepareStatement("UPDATE buyer_requests SET status=? WHERE request_id=?")) {
            ps.setString(1, next);
            ps.setInt(2, requestId);
            ps.executeUpdate();
        }
    }
}
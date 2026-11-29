package com.mycompany.agrimatch.db;

import com.mycompany.agrimatch.model.ReportSummary;
import com.mycompany.agrimatch.model.SaleRow;
import com.mycompany.agrimatch.model.SpoiledRow;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Read-only reports. A farmer sees only their own sales and losses; a buyer only their own purchases. */
public final class ReportService {

    private ReportService() {}

    // The same chain of joins is used by the sales list and the summary, so it is written once.
    private static final String SALE_JOINS =
            "FROM transactions t "
          + "JOIN reservations v     ON v.reservation_id = t.reservation_id "
          + "JOIN buyer_requests r   ON r.request_id     = v.request_id "
          + "JOIN buyers bu          ON bu.buyer_id      = r.buyer_id "
          + "JOIN crop_batches b     ON b.batch_id       = v.batch_id "
          + "JOIN farmers f          ON f.farmer_id      = b.farmer_id "
          + "JOIN crops c            ON c.crop_id        = b.crop_id ";

    /** "WHERE ..." that limits rows to the logged-in farmer or buyer; empty for staff. */
    private static String saleScope() {
        if (Access.farmerScope() != null) return "WHERE b.farmer_id = ? ";
        if (Access.buyerScope()  != null) return "WHERE r.buyer_id = ? ";
        return "";
    }

    /** Fills in the single ? that saleScope() added, if any. */
    private static void bindScope(PreparedStatement ps) throws SQLException {
        if (Access.farmerScope() != null) ps.setInt(1, Access.farmerScope());
        else if (Access.buyerScope() != null) ps.setInt(1, Access.buyerScope());
    }

    /** Every completed sale in scope, newest first. */
    public static List<SaleRow> sales() throws SQLException {
        String sql = "SELECT t.transaction_id, t.transaction_date, bu.full_name AS buyer, f.full_name AS farmer, "
                   + "       c.crop_name, t.quantity_sold, t.final_price_per_kg, t.total_amount "
                   + SALE_JOINS + saleScope()
                   + "ORDER BY t.transaction_date DESC, t.transaction_id DESC";

        List<SaleRow> out = new ArrayList<>();
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            bindScope(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new SaleRow(
                            rs.getInt("transaction_id"),
                            rs.getTimestamp("transaction_date").toLocalDateTime(),
                            rs.getString("buyer"),
                            rs.getString("farmer"),
                            rs.getString("crop_name"),
                            rs.getBigDecimal("quantity_sold"),
                            rs.getBigDecimal("final_price_per_kg"),
                            rs.getBigDecimal("total_amount")));
                }
            }
        }
        return out;
    }

    /** SPOILED batches in scope, most recently expired first, with the kg that had been sold from each. */
    public static List<SpoiledRow> spoiledBatches() throws SQLException {
        List<SpoiledRow> out = new ArrayList<>();
        if (Access.buyerScope() != null) return out;                 // buyers have no losses to see
        Integer farmer = Access.farmerScope();

        // LEFT JOIN keeps batches that never had any reservation (they would vanish with a plain JOIN).
        // The CASE inside SUM counts only COMPLETED reservations as "sold".
        String sql = "SELECT b.batch_id, f.full_name AS farmer, c.crop_name, b.quantity, b.price_per_kg, "
                   + "       DATE_ADD(b.harvest_date, INTERVAL c.shelf_life_days DAY) AS expiry_date, "
                   + "       COALESCE(SUM(CASE WHEN r.status = 'COMPLETED' THEN r.reserved_quantity END), 0) AS sold_qty "
                   + "FROM crop_batches b "
                   + "JOIN farmers f ON f.farmer_id = b.farmer_id "
                   + "JOIN crops c   ON c.crop_id   = b.crop_id "
                   + "LEFT JOIN reservations r ON r.batch_id = b.batch_id "
                   + "WHERE b.status = 'SPOILED' " + (farmer == null ? "" : "AND b.farmer_id = ? ")
                   + "GROUP BY b.batch_id, f.full_name, c.crop_name, b.quantity, b.price_per_kg, "
                   + "         b.harvest_date, c.shelf_life_days "
                   + "ORDER BY expiry_date DESC, b.batch_id DESC";

        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (farmer != null) ps.setInt(1, farmer);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new SpoiledRow(
                            rs.getInt("batch_id"),
                            rs.getString("farmer"),
                            rs.getString("crop_name"),
                            rs.getBigDecimal("quantity"),
                            rs.getBigDecimal("sold_qty"),
                            rs.getBigDecimal("price_per_kg"),
                            rs.getDate("expiry_date").toLocalDate()));
                }
            }
        }
        return out;
    }

    /** The headline numbers, for whoever is logged in. */
    public static ReportSummary summary() throws SQLException {
        int salesCount;
        BigDecimal kgSold, revenue;
        Double avgKm;
        int reqTotal = 0, reqDone = 0;

        try (Connection c = DBConnection.get()) {
            // 1. completed sales: how many, how many kg, how much money
            String salesSql = "SELECT COUNT(*), COALESCE(SUM(t.quantity_sold), 0), COALESCE(SUM(t.total_amount), 0) "
                            + SALE_JOINS + saleScope();
            try (PreparedStatement ps = c.prepareStatement(salesSql)) {
                bindScope(ps);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    salesCount = rs.getInt(1);
                    kgSold     = rs.getBigDecimal(2);
                    revenue    = rs.getBigDecimal(3);
                }
            }

            // 2. average distance of every live or finished reservation (NULL when none has a distance)
            String kmSql = "SELECT AVG(v.distance_km) FROM reservations v "
                         + "JOIN buyer_requests r ON r.request_id = v.request_id "
                         + "JOIN crop_batches b   ON b.batch_id   = v.batch_id "
                         + "WHERE v.status <> 'CANCELLED' "
                         + (Access.farmerScope() != null ? "AND b.farmer_id = ? "
                          : Access.buyerScope()  != null ? "AND r.buyer_id = ? " : "");
            try (PreparedStatement ps = c.prepareStatement(kmSql)) {
                bindScope(ps);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    double v = rs.getDouble(1);
                    avgKm = rs.wasNull() ? null : v;
                }
            }

            // 3. request fulfilment (cancelled requests are not counted); farmers have no requests of their own
            if (Access.farmerScope() == null) {
                Integer buyer = Access.buyerScope();
                String reqSql = "SELECT COUNT(*), COALESCE(SUM(status = 'FULFILLED'), 0) FROM buyer_requests "
                              + "WHERE status <> 'CANCELLED' " + (buyer == null ? "" : "AND buyer_id = ?");
                try (PreparedStatement ps = c.prepareStatement(reqSql)) {
                    if (buyer != null) ps.setInt(1, buyer);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        reqTotal = rs.getInt(1);
                        reqDone  = rs.getInt(2);
                    }
                }
            }
        }

        // 4. losses: reuse the spoiled list instead of writing the SQL a second time
        List<SpoiledRow> spoiled = spoiledBatches();
        BigDecimal kgLost = BigDecimal.ZERO, valueLost = BigDecimal.ZERO;
        for (SpoiledRow s : spoiled) {
            kgLost    = kgLost.add(s.lostQty());
            valueLost = valueLost.add(s.lostValue());
        }

        return new ReportSummary(salesCount, kgSold, revenue,
                spoiled.size(), kgLost, valueLost, reqTotal, reqDone, avgKm);
    }
}
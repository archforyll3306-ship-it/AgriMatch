package com.mycompany.agrimatch.db;

import java.sql.*;
import java.time.LocalDate;

public class BatchService {
    private static final double EPS = 0.001;

    /** Adds a harvested batch and lists it right away. Returns the new batch_id. */
    public static int addBatch(int farmerId, int cropId, double quantity,
                               double pricePerKg, LocalDate harvestDate) throws SQLException {
        Access.requireFarmer(farmerId);
        if (quantity <= 0)    throw new IllegalStateException("Quantity must be more than 0.");
        if (pricePerKg < 0)   throw new IllegalStateException("Price cannot be negative.");
        if (harvestDate == null) throw new IllegalStateException("Harvest date is required.");
        if (harvestDate.isAfter(LocalDate.now()))
            throw new IllegalStateException("Harvest date cannot be in the future.");

        try (Connection c = DBConnection.get()) {
            int shelfLife = lookupShelfLife(c, cropId);          // also proves the crop exists
            requireExists(c, "SELECT 1 FROM farmers WHERE farmer_id = ?", farmerId, "Farmer not found.");

            if (harvestDate.plusDays(shelfLife).isBefore(LocalDate.now()))
                throw new IllegalStateException("This batch is already past its shelf life.");

            String sql = "INSERT INTO crop_batches (farmer_id, crop_id, quantity, price_per_kg, "
                       + "harvest_date, status) VALUES (?,?,?,?,?, 'LISTED')";
            try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, farmerId);
                ps.setInt(2, cropId);
                ps.setBigDecimal(3, java.math.BigDecimal.valueOf(quantity));
                ps.setBigDecimal(4, java.math.BigDecimal.valueOf(pricePerKg));
                ps.setDate(5, Date.valueOf(harvestDate));
                ps.executeUpdate();
                try (ResultSet k = ps.getGeneratedKeys()) {
                    k.next();
                    return k.getInt(1);
                }
            }
        }
    }
    
     /**
     * Changes a batch's quantity, price and harvest date. Only LISTED or RESERVED batches can be edited, and the
     * quantity cannot drop below the kg already reserved or sold. Existing reservations keep the price they
     * were made at. The batch status is re-worked from the new numbers.
     */
    public static void updateBatch(int batchId, double quantity, double pricePerKg, LocalDate harvestDate)
            throws SQLException {
        if (quantity <= 0)    throw new IllegalStateException("Quantity must be more than 0.");
        if (pricePerKg < 0)   throw new IllegalStateException("Price cannot be negative.");
        if (harvestDate == null) throw new IllegalStateException("Harvest date is required.");
        if (harvestDate.isAfter(LocalDate.now()))
            throw new IllegalStateException("Harvest date cannot be in the future.");

        try (Connection c = DBConnection.get()) {
            c.setAutoCommit(false);
            try {
                int farmerId, cropId; String status;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT farmer_id, crop_id, status FROM crop_batches WHERE batch_id = ? FOR UPDATE")) {
                    ps.setInt(1, batchId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new IllegalStateException("Batch not found.");
                        farmerId = rs.getInt(1);
                        cropId = rs.getInt(2);
                        status = rs.getString(3);
                    }
                }
                Access.requireFarmer(farmerId);
                if (!status.equals("LISTED") && !status.equals("RESERVED"))
                    throw new IllegalStateException(
                            "Only listed or reserved batches can be edited (this one is " + status + ").");

                double committed = kgOnReservations(c, batchId, "'PENDING','CONFIRMED','COMPLETED'");
                double sold      = kgOnReservations(c, batchId, "'COMPLETED'");
                if (quantity + EPS < committed)
                    throw new IllegalStateException(String.format(
                            "%.0f kg of this batch is already reserved or sold, so the quantity cannot go below that.",
                            committed));
                if (harvestDate.plusDays(lookupShelfLife(c, cropId)).isBefore(LocalDate.now()))
                    throw new IllegalStateException("This batch would already be past its shelf life.");

                String newStatus = sold >= quantity - EPS ? "SOLD"
                                 : committed >= quantity - EPS ? "RESERVED" : "LISTED";
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE crop_batches SET quantity = ?, price_per_kg = ?, harvest_date = ?, status = ? "
                      + "WHERE batch_id = ?")) {
                    ps.setBigDecimal(1, java.math.BigDecimal.valueOf(quantity));
                    ps.setBigDecimal(2, java.math.BigDecimal.valueOf(pricePerKg));
                    ps.setDate(3, Date.valueOf(harvestDate));
                    ps.setString(4, newStatus);
                    ps.setInt(5, batchId);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /**
     * Deletes a batch that has never had a reservation (not even a cancelled one). Batches with any
     * reservation history stay, because the sales and spoilage reports depend on them.
     */
    public static void deleteBatch(int batchId) throws SQLException {
        try (Connection c = DBConnection.get()) {
            c.setAutoCommit(false);
            try {
                int farmerId;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT farmer_id FROM crop_batches WHERE batch_id = ? FOR UPDATE")) {
                    ps.setInt(1, batchId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new IllegalStateException("Batch not found.");
                        farmerId = rs.getInt(1);
                    }
                }
                Access.requireFarmer(farmerId);

                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT COUNT(*) FROM reservations WHERE batch_id = ?")) {
                    ps.setInt(1, batchId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        if (rs.getInt(1) > 0)
                            throw new IllegalStateException(
                                    "This batch has reservations on record (even cancelled ones), "
                                  + "so it is kept for the reports and cannot be deleted.");
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM crop_batches WHERE batch_id = ?")) {
                    ps.setInt(1, batchId);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Kilograms on this batch's reservations with one of the given statuses (a fixed list written in the code). */
    private static double kgOnReservations(Connection c, int batchId, String statusList) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COALESCE(SUM(reserved_quantity),0) FROM reservations WHERE batch_id = ? "
              + "AND status IN (" + statusList + ")")) {
            ps.setInt(1, batchId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getDouble(1);
            }
        }
    }
    
    private static int lookupShelfLife(Connection c, int cropId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT shelf_life_days FROM crops WHERE crop_id = ?")) {
            ps.setInt(1, cropId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException("Crop not found.");
                return rs.getInt(1);
            }
        }
    }

    private static void requireExists(Connection c, String sql, int id, String message) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException(message);
            }
        }
    }
}
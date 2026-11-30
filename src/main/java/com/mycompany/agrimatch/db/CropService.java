package com.mycompany.agrimatch.db;

import java.sql.*;

/** Adds a crop with its shelf-life estimate. The estimate drives the urgency score in matching. */
public final class CropService {

    private CropService() {}

    /** Farmers and staff only. Returns the new crop_id. */
    public static int addCrop(String name, int shelfLifeDays) throws SQLException {
        Access.requireStaffOrFarmer();

        String clean = name == null ? "" : name.trim().replaceAll("\\s+", " ");
        if (clean.length() < 2)
            throw new IllegalStateException("Crop name is required (at least 2 characters).");
        if (clean.length() > 100)
            throw new IllegalStateException("Crop name is too long (100 characters at most).");
        if (shelfLifeDays < 1 || shelfLifeDays > 90)
            throw new IllegalStateException("Shelf life must be between 1 and 90 days.");
        clean = clean.substring(0, 1).toUpperCase() + clean.substring(1);

        try (Connection c = DBConnection.get()) {
            try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM crops WHERE LOWER(crop_name) = LOWER(?)")) {
                ps.setString(1, clean);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) throw new IllegalStateException("The crop \"" + clean + "\" already exists.");
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO crops (crop_name, shelf_life_days) VALUES (?,?)", Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, clean);
                ps.setInt(2, shelfLifeDays);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) { keys.next(); return keys.getInt(1); }
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalStateException("That crop already exists.");
        }
    }
}
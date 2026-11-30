package com.mycompany.agrimatch.db;

import java.sql.*;

/** Adds farmers and buyers. The address and coordinates come from the chosen barangay. */
public final class RegistrationService {

    private RegistrationService() {}

    public static int addFarmer(String name, String contact, int barangayId) throws SQLException {
        try (Connection c = DBConnection.get()) {
            return add(c, "farmers", "farmer", name, contact, barangayId);
        }
    }

    public static int addBuyer(String name, String contact, int barangayId) throws SQLException {
        try (Connection c = DBConnection.get()) {
            return add(c, "buyers", "buyer", name, contact, barangayId);
        }
    }

    /** Same as addFarmer, on a connection the caller controls (sign-up saves the person and the login together). */
    static int addFarmer(Connection c, String name, String contact, int barangayId) throws SQLException {
        return add(c, "farmers", "farmer", name, contact, barangayId);
    }

    /** Same as addBuyer, on a connection the caller controls. */
    static int addBuyer(Connection c, String name, String contact, int barangayId) throws SQLException {
        return add(c, "buyers", "buyer", name, contact, barangayId);
    }

    // 'table' is only ever "farmers" or "buyers", passed in by the methods above, never by a user.
    private static int add(Connection c, String table, String label, String name, String contact, int barangayId)
            throws SQLException {
        String cleanContact = Phone.normalize(contact);

        // 1. check what was typed (no database needed yet)
        String cleanName = name == null ? "" : name.trim();
        if (cleanName.isEmpty())
            throw new IllegalStateException("Name is required.");
        if (cleanName.length() > 100)
            throw new IllegalStateException("Name is too long (100 characters at most).");
        

        // 2. the barangay gives us the address and the coordinates
        String barangay; double lat, lon;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT name, latitude, longitude FROM barangays WHERE barangay_id=?")) {
            ps.setInt(1, barangayId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException("Please choose a barangay from the list.");
                barangay = rs.getString("name");
                lat = rs.getDouble("latitude");
                lon = rs.getDouble("longitude");
            }
        }

       // 3. the same phone number cannot be registered twice (farmers and buyers share one pool)
        Phone.requireFree(c, cleanContact, null, -1);

        // 4. save
        String sql = "INSERT INTO " + table
                   + " (full_name, contact_number, address, latitude, longitude) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cleanName);
            ps.setString(2, cleanContact);
            ps.setString(3, barangay + ", Davao City");
            ps.setDouble(4, lat);
            ps.setDouble(5, lon);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }
}
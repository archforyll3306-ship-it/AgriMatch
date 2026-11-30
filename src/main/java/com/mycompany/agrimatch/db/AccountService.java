package com.mycompany.agrimatch.db;

import com.mycompany.agrimatch.db.AuthService.User;
import java.sql.*;

/**
 * "My account": the logged-in user edits their own details, changes their password or deletes the account.
 * Every method works on AuthService.current() only, so nobody can touch someone else's account from here.
 */
public final class AccountService {

    private AccountService() {}

    /** What the Settings screen shows. fullName / contact / barangayId are null for staff accounts. */
    public record Profile(String username, String role, String fullName, String contact, Integer barangayId) {}

    private static User me() {
        User u = AuthService.current();
        if (u == null) throw new IllegalStateException("You are not logged in.");
        return u;
    }

    // ---------------------------------------------------------------- read

    public static Profile load() throws SQLException {
        User u = me();
        if (u.isStaff()) return new Profile(u.username(), u.role(), null, null, null);

        String table = u.isFarmer() ? "farmers" : "buyers";
        String idCol = u.isFarmer() ? "farmer_id" : "buyer_id";
        int personId = u.isFarmer() ? u.farmerId() : u.buyerId();

        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT full_name, contact_number, address FROM " + table + " WHERE " + idCol + " = ?")) {
            ps.setInt(1, personId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException("Your profile could not be found.");
                String address = rs.getString("address");
                Integer barangayId = null;
                // the address is saved as "<barangay>, Davao City", so the barangay can be found again
                try (Statement st = c.createStatement();
                     ResultSet b = st.executeQuery("SELECT barangay_id, name FROM barangays")) {
                    while (b.next())
                        if ((b.getString("name") + ", Davao City").equals(address)) barangayId = b.getInt("barangay_id");
                }
                return new Profile(u.username(), u.role(), rs.getString("full_name"),
                                   rs.getString("contact_number"), barangayId);
            }
        }
    }

    // ---------------------------------------------------------------- edit details

    /** Saves username (everyone) and name / phone / barangay (farmers and buyers) in one transaction. */
    public static void updateProfile(String name, String contact, int barangayId, String username)
            throws SQLException {
        User u = me();

        String newUser = username == null ? "" : username.trim();
        if (!newUser.matches("[A-Za-z0-9_.]{3,50}"))
            throw new IllegalStateException("Username must be 3 to 50 letters, digits, dots or underscores.");

        try (Connection c = DBConnection.get()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT 1 FROM users WHERE username = ? AND user_id <> ?")) {
                    ps.setString(1, newUser);
                    ps.setInt(2, u.id());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) throw new IllegalStateException("That username is already taken.");
                    }
                }

                if (!u.isStaff()) updatePerson(c, u, name, contact, barangayId);

                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE users SET username = ? WHERE user_id = ?")) {
                    ps.setString(1, newUser);
                    ps.setInt(2, u.id());
                    ps.executeUpdate();
                }
                c.commit();
                AuthService.setCurrent(new User(u.id(), newUser, u.role(), u.farmerId(), u.buyerId()));

            } catch (SQLIntegrityConstraintViolationException e) {      // someone else saved the same value first
                c.rollback();
                throw new IllegalStateException("That username or phone number is already registered.");
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    private static void updatePerson(Connection c, User u, String name, String contact, int barangayId)
            throws SQLException {
        String table = u.isFarmer() ? "farmers" : "buyers";
        String idCol = u.isFarmer() ? "farmer_id" : "buyer_id";
        int personId = u.isFarmer() ? u.farmerId() : u.buyerId();

        String cleanName = name == null ? "" : name.trim();
        if (cleanName.isEmpty())        throw new IllegalStateException("Name is required.");
        if (cleanName.length() > 100)   throw new IllegalStateException("Name is too long (100 characters at most).");

        // an unchanged number is always fine (older accounts may predate the 09xxxxxxxxx rule)
        String current;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT contact_number FROM " + table + " WHERE " + idCol + " = ?")) {
            ps.setInt(1, personId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException("Your profile could not be found.");
                current = rs.getString(1);
            }
        }
        String typed = contact == null ? "" : contact.replaceAll("[\\s\\-()]", "");
        String number;
        if (typed.equals(current)) {
            number = current;
        } else {
            number = Phone.normalize(contact);
            Phone.requireFree(c, number, table, personId);
        }

        String barangay; double lat, lon;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT name, latitude, longitude FROM barangays WHERE barangay_id = ?")) {
            ps.setInt(1, barangayId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException("Please choose a barangay from the list.");
                barangay = rs.getString("name");
                lat = rs.getDouble("latitude");
                lon = rs.getDouble("longitude");
            }
        }

        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE " + table + " SET full_name=?, contact_number=?, address=?, latitude=?, longitude=? "
              + "WHERE " + idCol + "=?")) {
            ps.setString(1, cleanName);
            ps.setString(2, number);
            ps.setString(3, barangay + ", Davao City");
            ps.setDouble(4, lat);
            ps.setDouble(5, lon);
            ps.setInt(6, personId);
            ps.executeUpdate();
        }
    }

    // ---------------------------------------------------------------- password

    public static void changePassword(String currentPassword, String newPassword, String confirm)
            throws SQLException {
        User u = me();
        if (newPassword == null || newPassword.length() < 6)
            throw new IllegalStateException("New password must be at least 6 characters.");
        if (!newPassword.equals(confirm))
            throw new IllegalStateException("The two new passwords do not match.");

        try (Connection c = DBConnection.get()) {
            requirePassword(c, u, currentPassword);
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE users SET password_hash = ? WHERE user_id = ?")) {
                ps.setString(1, AuthService.sha256(newPassword));
                ps.setInt(2, u.id());
                ps.executeUpdate();
            }
        }
    }

    private static void requirePassword(Connection c, User u, String password) throws SQLException {
        if (password == null || password.isEmpty())
            throw new IllegalStateException("Enter your current password.");
        try (PreparedStatement ps = c.prepareStatement("SELECT password_hash FROM users WHERE user_id = ?")) {
            ps.setInt(1, u.id());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !rs.getString(1).equalsIgnoreCase(AuthService.sha256(password)))
                    throw new IllegalStateException("Wrong password.");
            }
        }
    }

    // ---------------------------------------------------------------- delete

    /**
     * Deletes the login and the farmer/buyer record. Needs the password. Refused while a reservation is still
     * pending or confirmed. Sales history stays for the reports: if the person has any, the record is kept
     * but anonymised ("Deleted farmer"), and their unsold batches / open requests are taken off the market.
     * Staff accounts cannot be deleted here.
     */
    public static void deleteAccount(String password) throws SQLException {
        User u = me();
        if (u.isStaff())
            throw new IllegalStateException("Staff accounts cannot be deleted from the app.");

        try (Connection c = DBConnection.get()) {
            requirePassword(c, u, password);
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
                    ps.setInt(1, u.id());
                    ps.executeUpdate();
                }
                if (u.isFarmer()) removeFarmer(c, u.farmerId());
                else              removeBuyer(c, u.buyerId());
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
        AuthService.logout();
    }

    private static final String IN_PROGRESS_MSG =
            "You still have reservations in progress. Complete or cancel them first, then delete your account.";

    private static void removeFarmer(Connection c, int farmerId) throws SQLException {
        if (count(c, "SELECT COUNT(*) FROM reservations r JOIN crop_batches b ON b.batch_id = r.batch_id "
                   + "WHERE b.farmer_id = ? AND r.status IN ('PENDING','CONFIRMED')", farmerId) > 0)
            throw new IllegalStateException(IN_PROGRESS_MSG);

        // batches that never had a reservation can simply go
        run(c, "DELETE FROM crop_batches WHERE farmer_id = ? AND NOT EXISTS "
             + "(SELECT 1 FROM reservations r WHERE r.batch_id = crop_batches.batch_id)", farmerId);

        if (count(c, "SELECT COUNT(*) FROM crop_batches WHERE farmer_id = ?", farmerId) > 0) {
            // history exists: take leftover stock off the market and keep an anonymous record for the reports
            run(c, "UPDATE crop_batches SET status = 'SOLD' WHERE farmer_id = ? AND status IN ('LISTED','RESERVED')",
                farmerId);
            anonymise(c, "farmers", "farmer_id", farmerId, "Deleted farmer");
        } else {
            run(c, "DELETE FROM farmers WHERE farmer_id = ?", farmerId);
        }
    }

    private static void removeBuyer(Connection c, int buyerId) throws SQLException {
        if (count(c, "SELECT COUNT(*) FROM reservations r JOIN buyer_requests q ON q.request_id = r.request_id "
                   + "WHERE q.buyer_id = ? AND r.status IN ('PENDING','CONFIRMED')", buyerId) > 0)
            throw new IllegalStateException(IN_PROGRESS_MSG);

        run(c, "DELETE FROM buyer_requests WHERE buyer_id = ? AND NOT EXISTS "
             + "(SELECT 1 FROM reservations r WHERE r.request_id = buyer_requests.request_id)", buyerId);

        if (count(c, "SELECT COUNT(*) FROM buyer_requests WHERE buyer_id = ?", buyerId) > 0) {
            run(c, "UPDATE buyer_requests SET status = 'CANCELLED' "
                 + "WHERE buyer_id = ? AND status IN ('OPEN','PARTIALLY_FULFILLED')", buyerId);
            anonymise(c, "buyers", "buyer_id", buyerId, "Deleted buyer");
        } else {
            run(c, "DELETE FROM buyers WHERE buyer_id = ?", buyerId);
        }
    }

    // the placeholder number is unique per person and frees the real number for reuse
    private static void anonymise(Connection c, String table, String idCol, int id, String label)
            throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE " + table + " SET full_name = ?, contact_number = ? WHERE " + idCol + " = ?")) {
            ps.setString(1, label);
            ps.setString(2, "deleted-" + id);
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    private static int count(Connection c, String sql, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    private static void run(Connection c, String sql, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
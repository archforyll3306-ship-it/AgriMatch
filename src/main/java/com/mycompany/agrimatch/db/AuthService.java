package com.mycompany.agrimatch.db;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AuthService {

    /** Who is logged in. farmerId is set only for FARMER accounts, buyerId only for BUYER accounts. */
    public record User(int id, String username, String role, Integer farmerId, Integer buyerId) {
        /** ADMIN and COORDINATOR can see and do everything. */
        public boolean isStaff()   { return role.equals("ADMIN") || role.equals("COORDINATOR"); }
        public boolean isFarmer()  { return role.equals("FARMER"); }
        public boolean isBuyer()   { return role.equals("BUYER"); }
    }

    private static User current;

    public static User current() { return current; }
    public static void logout()  { current = null; }

    /** Used by Settings after the username changes, so the sidebar and checks see the new name. */
    static void setCurrent(User u) { current = u; }

        /** Checks the username and password. Returns the User, or throws a readable message. */
    public static User login(String username, String password) throws SQLException {
        if (username == null || username.isBlank() || password == null || password.isEmpty())
            throw new IllegalStateException("Enter your username and password.");

        String sql = "SELECT user_id, username, role, password_hash, farmer_id, buyer_id "
                   + "FROM users WHERE username = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                // same message for "no such user" and "wrong password" so nobody can guess usernames
                if (!rs.next() || !PasswordHasher.verify(password, rs.getString("password_hash")))
                    throw new IllegalStateException("Wrong username or password.");

                int userId = rs.getInt("user_id");
                String stored = rs.getString("password_hash");
                String role = rs.getString("role");
                Integer farmerId = (Integer) rs.getObject("farmer_id");
                Integer buyerId  = (Integer) rs.getObject("buyer_id");
                if (role.equals("FARMER") && farmerId == null)
                    throw new IllegalStateException("This farmer account is not linked to a farmer record.");
                if (role.equals("BUYER") && buyerId == null)
                    throw new IllegalStateException("This buyer account is not linked to a buyer record.");

                if (PasswordHasher.needsUpgrade(stored)) upgradeHash(c, userId, password);

                current = new User(userId, rs.getString("username"), role, farmerId, buyerId);
                StockService.autoExpire();   // clean up expired batches and their waiting reservations
                return current;
            }
        }
    }

    /** Re-saves an old SHA-256 password in the new salted format. A failure here never blocks the login. */
    private static void upgradeHash(Connection c, int userId, String password) {
        try (PreparedStatement ps = c.prepareStatement("UPDATE users SET password_hash = ? WHERE user_id = ?")) {
            ps.setString(1, PasswordHasher.hash(password));
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Could not upgrade the password hash (is users.password_hash VARCHAR(255)?): "
                    + e.getMessage());
        }
    }

    /** SHA-256 as 64 hex characters, the same format SQL's SHA2(x, 256) produces. */
    public static String sha256(String text) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
package com.mycompany.agrimatch.db;

import java.sql.*;

/** Self-registration. Only farmers and buyers can sign up; staff accounts are never created here. */
public final class SignupService {

    private SignupService() {}

    /**
     * Creates the farmer/buyer record AND their login in one transaction, so you never get one without
     * the other. role must be "FARMER" or "BUYER". Returns the new user_id.
     */
    public static int signUp(String role, String name, String contact, int barangayId,
                             String username, String password) throws SQLException {
        // the rule lives here (not only in the screen): nobody can sign up as a coordinator or admin
        if (!"FARMER".equals(role) && !"BUYER".equals(role))
            throw new IllegalStateException("Choose whether you are a farmer or a buyer.");

        String user = username == null ? "" : username.trim();
        if (!user.matches("[A-Za-z0-9_.]{3,50}"))
            throw new IllegalStateException("Username must be 3 to 50 letters, digits, dots or underscores.");
        if (password == null || password.length() < 6)
            throw new IllegalStateException("Password must be at least 6 characters.");

        try (Connection c = DBConnection.get()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM users WHERE username = ?")) {
                    ps.setString(1, user);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) throw new IllegalStateException("That username is already taken.");
                    }
                }

                boolean farmer = role.equals("FARMER");
                int personId = farmer ? RegistrationService.addFarmer(c, name, contact, barangayId)
                                      : RegistrationService.addBuyer(c, name, contact, barangayId);

                int userId;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO users (username, password_hash, role, farmer_id, buyer_id) VALUES (?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, user);
                    ps.setString(2, PasswordHasher.hash(password));
                    ps.setString(3, role);
                    if (farmer) { ps.setInt(4, personId); ps.setNull(5, Types.INTEGER); }
                    else        { ps.setNull(4, Types.INTEGER); ps.setInt(5, personId); }
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) { keys.next(); userId = keys.getInt(1); }
                }
                c.commit();
                return userId;

            } catch (SQLIntegrityConstraintViolationException e) {   // two people raced for the same value
                c.rollback();
                throw new IllegalStateException("That username or phone number is already registered.");
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
package com.mycompany.agrimatch.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** One place for the phone number rules, so sign-up, the admin screens and Settings all agree. */
public final class Phone {

    private Phone() {}

    /** A problem with the phone number. The screens catch this one to show the message under the field. */
    public static class PhoneException extends IllegalStateException {
        public PhoneException(String message) { super(message); }
    }

    /**
     * Cleans what was typed and checks it. Accepts 09171234567, 0917 123 4567, 0917-123-4567,
     * +639171234567 and 639171234567; always returns the 11-digit form 09171234567.
     */
    public static String normalize(String raw) {
        String s = raw == null ? "" : raw.replaceAll("[\\s\\-()]", "");
        if (s.isEmpty())
            throw new PhoneException("Contact number is required.");
        if (!s.matches("\\+?\\d+"))
            throw new PhoneException("Contact number can only have digits (and + at the start).");

        if (s.startsWith("+63"))                            s = "0" + s.substring(3);
        else if (s.startsWith("63") && s.length() == 12)   s = "0" + s.substring(2);

        if (!s.matches("09\\d{9}"))
            throw new PhoneException("Enter a valid mobile number: 11 digits starting with 09 (e.g. 09171234567).");
        return s;
    }

    /**
     * The same number cannot belong to two people, whether farmer or buyer.
     * ignoreTable/ignoreId skip the person who is editing their own record (use null / -1 when adding).
     */
    public static void requireFree(Connection c, String number, String ignoreTable, int ignoreId)
            throws SQLException {
        check(c, "farmers", "farmer_id", number, ignoreTable, ignoreId);
        check(c, "buyers",  "buyer_id",  number, ignoreTable, ignoreId);
    }

    // table and idColumn are fixed strings passed in above, never typed by a user
    private static void check(Connection c, String table, String idColumn, String number,
                              String ignoreTable, int ignoreId) throws SQLException {
        boolean skipSelf = table.equals(ignoreTable);
        String sql = "SELECT 1 FROM " + table + " WHERE contact_number = ?"
                   + (skipSelf ? " AND " + idColumn + " <> ?" : "") + " LIMIT 1";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, number);
            if (skipSelf) ps.setInt(2, ignoreId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next())
                    throw new PhoneException("That phone number is already registered to another account.");
            }
        }
    }
}
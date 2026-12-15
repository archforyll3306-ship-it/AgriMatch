package com.mycompany.agrimatch.db;

import com.mycompany.agrimatch.model.ClearanceRuleRow;
import java.sql.*;
import java.util.*;

/** Clearance rules managed by staff: "this many days left or fewer -> this percent off". */
public final class ClearanceService {

    private ClearanceService() {}

    /** All rules, fewest days first. Anyone may read; only staff may change. */
    public static List<ClearanceRuleRow> list() throws SQLException {
        List<ClearanceRuleRow> out = new ArrayList<>();
        try (Connection c = DBConnection.get();
             ResultSet rs = c.createStatement().executeQuery(
                     "SELECT rule_id, max_days_left, discount_pct FROM clearance_rules ORDER BY max_days_left")) {
            while (rs.next()) out.add(new ClearanceRuleRow(rs.getInt(1), rs.getInt(2), rs.getDouble(3)));
        }
        return out;
    }

    public static void add(int maxDaysLeft, double discountPct) throws SQLException {
        Access.requireStaff();
        if (maxDaysLeft < 0)
            throw new IllegalStateException("Days left cannot be negative.");
        if (discountPct <= 0 || discountPct >= 100)
            throw new IllegalStateException("Discount must be above 0 and below 100.");

        try (Connection c = DBConnection.get()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT 1 FROM clearance_rules WHERE max_days_left=?")) {
                ps.setInt(1, maxDaysLeft);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) throw new IllegalStateException(
                            "There is already a rule for " + maxDaysLeft + " day(s). Delete it first.");
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO clearance_rules (max_days_left, discount_pct) VALUES (?,?)")) {
                ps.setInt(1, maxDaysLeft);
                ps.setDouble(2, discountPct);
                ps.executeUpdate();
            }
        }
    }

    public static void delete(int ruleId) throws SQLException {
        Access.requireStaff();
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement("DELETE FROM clearance_rules WHERE rule_id=?")) {
            ps.setInt(1, ruleId);
            if (ps.executeUpdate() == 0)
                throw new IllegalStateException("That rule no longer exists.");
        }
    }
}
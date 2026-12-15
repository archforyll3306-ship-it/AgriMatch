package com.mycompany.agrimatch.model;

/** One row of clearance_rules, for the Settings table. */
public record ClearanceRuleRow(int id, int maxDaysLeft, double discountPct) {}
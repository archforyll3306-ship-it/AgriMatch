package com.mycompany.agrimatch.matching;

import java.util.*;

public class ClearancePricerTest {
    static final List<ClearancePricer.Rule> RULES =
            List.of(new ClearancePricer.Rule(3, 15), new ClearancePricer.Rule(1, 30));

    static void check(String name, double got, double expected) {
        if (Math.abs(got - expected) > 0.001)
            throw new AssertionError(name + ": expected " + expected + " but got " + got);
        System.out.println("PASS " + name + " -> " + got);
    }

    public static void main(String[] a) {
        check("C1 no rule applies",     ClearancePricer.price(40, 5, RULES), 40.0);
        check("C2 mild rule",           ClearancePricer.price(40, 3, RULES), 34.0);
        check("C3 tightest rule wins",  ClearancePricer.price(40, 1, RULES), 28.0);
        check("C4 expiry day",          ClearancePricer.price(40, 0, RULES), 28.0);
        check("C5 no rules configured", ClearancePricer.price(40, 1, List.of()), 40.0);
        check("C6 rounds to centavos",  ClearancePricer.price(33.33, 1, RULES), 23.33);
    }
}
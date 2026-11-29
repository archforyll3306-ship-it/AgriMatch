package com.mycompany.agrimatch.db;

import com.mycompany.agrimatch.model.ReportSummary;

public class ReportTest {
    static void show(String who) throws Exception {
        ReportSummary s = ReportService.summary();
        System.out.println("== " + who + " ==");
        System.out.println("sales listed : " + ReportService.sales().size() + " (summary says " + s.salesCount() + ")");
        System.out.println("kg sold      : " + s.kgSold() + "   revenue: P" + s.revenue());
        System.out.println("spoiled      : " + s.spoiledBatches() + " batch(es), " + s.kgLost()
                + " kg lost, worth P" + s.valueLost());
        System.out.println("requests     : " + s.requestsFulfilled() + " of " + s.requestsTotal()
                + " fulfilled (" + Math.round(s.fulfillmentRate() * 100) + "%)");
        System.out.println("avg distance : " + (s.avgDistanceKm() == null ? "n/a" : String.format("%.1f km", s.avgDistanceKm())));
    }

    public static void main(String[] args) throws Exception {
        AuthService.login("admin", "admin123");   show("admin (everything)");
        AuthService.login("farmer1", "farmer123"); show("farmer1 (own data)");
        AuthService.login("buyer1", "buyer123");   show("buyer1 (own data)");
        AuthService.logout();
    }
}
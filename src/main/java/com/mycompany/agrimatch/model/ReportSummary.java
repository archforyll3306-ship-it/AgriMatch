package com.mycompany.agrimatch.model;

import java.math.BigDecimal;

/** The headline numbers for the Reports screen and the dashboard. */
public record ReportSummary(int salesCount, BigDecimal kgSold, BigDecimal revenue,
                            int spoiledBatches, BigDecimal kgLost, BigDecimal valueLost,
                            int requestsTotal, int requestsFulfilled, Double avgDistanceKm) {

    /** Share of requests that were fully served, 0 to 1 (0 when there are no requests). */
    public double fulfillmentRate() {
        return requestsTotal == 0 ? 0 : (double) requestsFulfilled / requestsTotal;
    }
}
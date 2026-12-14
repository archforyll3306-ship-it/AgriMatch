/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.agrimatch.matching;



import com.mycompany.agrimatch.model.AvailableBatch;
import java.util.*;

/** Orders batches so the ones closest to expiry come out first. */
public final class ShelfLifeQueue {

    // fewest days left first; if tied, the bigger batch first; then lowest id so results are repeatable
    private static final Comparator<AvailableBatch> URGENCY_ORDER =
            Comparator.comparingInt(AvailableBatch::daysLeft)
                      .thenComparing(AvailableBatch::remainingQty, Comparator.reverseOrder())
                      .thenComparingInt(AvailableBatch::batchId);

    private ShelfLifeQueue() {}

    /** The n most urgent sellable batches, most urgent first. */
    public static List<AvailableBatch> mostUrgent(List<AvailableBatch> batches, int n) {
        PriorityQueue<AvailableBatch> queue = new PriorityQueue<>(URGENCY_ORDER);
        for (AvailableBatch b : batches) {
            if (b.remainingQty() > 0 && b.daysLeft() >= 0) queue.add(b);   // skip empty and expired
        }
        List<AvailableBatch> out = new ArrayList<>();
        while (out.size() < n && !queue.isEmpty()) out.add(queue.poll());
        return out;
    }
}
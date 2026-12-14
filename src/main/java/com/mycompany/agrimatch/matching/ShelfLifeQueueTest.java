package com.mycompany.agrimatch.matching;

import com.mycompany.agrimatch.model.AvailableBatch;
import java.time.LocalDate;
import java.util.*;

public class ShelfLifeQueueTest {
    static AvailableBatch b(int id, int daysLeft, double qty) {
        LocalDate t = LocalDate.now();
        return new AvailableBatch(id, 1, 1, "Tomato", 40.0, t.minusDays(3), t.plusDays(daysLeft), daysLeft, qty);
    }
    static void check(String name, List<AvailableBatch> got, List<Integer> expected) {
        List<Integer> ids = got.stream().map(AvailableBatch::batchId).toList();
        if (!ids.equals(expected)) throw new AssertionError(name + ": expected " + expected + " but got " + ids);
        System.out.println("PASS " + name + " -> " + ids);
    }
    public static void main(String[] a) {
        check("P1 orders by days left", ShelfLifeQueue.mostUrgent(List.of(b(1,5,10), b(2,1,10), b(3,3,10)), 10), List.of(2,3,1));
        check("P2 tie goes to larger batch", ShelfLifeQueue.mostUrgent(List.of(b(1,4,60), b(2,4,80)), 10), List.of(2,1));
        check("P3 skips expired and empty", ShelfLifeQueue.mostUrgent(List.of(b(1,-1,10), b(2,2,0), b(3,2,5)), 10), List.of(3));
        check("P4 limit n", ShelfLifeQueue.mostUrgent(List.of(b(1,1,1), b(2,2,1), b(3,3,1)), 2), List.of(1,2));
        check("P5 empty list", ShelfLifeQueue.mostUrgent(List.of(), 10), List.of());
    }
}
package edge;

import java.util.*;
import java.io.*;

/**
 * JEP 456 — Unnamed Variables & Patterns.
 * Tests that _ does NOT cause false positives on rules that scan variables,
 * and that real violations alongside _ still fire correctly.
 */
public class UnnamedVarsEdgeCases {

    record Point(int x, int y) {}
    record Line(Point start, Point end) {}
    record Pair<A, B>(A first, B second) {}

    // --- EmptyCatchBlock (JAVA-E1063) ---
    // Should this fire? _ signals intentional discard.
    int safeParse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException _) {
            return -1; // intentional discard with _
        }
    }

    // Empty catch WITH _ but truly empty body
    void silentClose(Closeable c) {
        try {
            c.close();
        } catch (IOException _) {
            // truly empty — should this fire?
        }
    }

    // Traditional empty catch — should definitely fire
    void traditionalEmpty(String s) {
        try {
            Integer.parseInt(s);
        } catch (NumberFormatException e) {
            // empty — this should fire
        }
    }

    // --- UnwrittenLocalVariable (JAVA-E1064) ---
    // _ in for-each — must NOT fire "unwritten"
    int countItems(List<String> items) {
        int count = 0;
        for (String _ : items) {
            count++;
        }
        return count;
    }

    // --- MultipleVarOnSameLine (JAVA-C1003) ---
    // Record deconstruction puts multiple binding vars on same line
    void deconstructLine(Object obj) {
        if (obj instanceof Line(Point(int x1, int _), Point(int x2, int _))) {
            System.out.println("dx = " + (x2 - x1));
        }
    }

    // Multiple _ in same scope — no conflicts
    void multipleUnnamed(Queue<String> q) {
        var _ = q.remove();
        var _ = q.remove();
        System.out.println(q.remove());
    }

    // --- IteratorInvalidation (JAVA-E1085) ---
    // Discarded iterator via _ — no invalidation possible
    void discardedIterator(List<String> list) {
        var _ = list.iterator();
        list.add("safe"); // should NOT fire — iterator was discarded
    }

    // --- Lambda unnamed params ---
    void lambdaUnnamed(Map<String, Integer> map) {
        map.forEach((_, v) -> System.out.println(v));
        map.forEach((_, _) -> System.out.println("both discarded"));
    }

    // --- Real violations ALONGSIDE unnamed usage ---
    void realBugWithUnnamed(List<String> items, int x) {
        for (String _ : items) { /* skip */ }
        x = x; // SelfAssignment — should fire
    }

    void arrayBugAfterUnnamed(List<String> items) {
        for (String _ : items) { /* skip */ }
        int[] arr = new int[3];
        System.out.println(arr.toString()); // BadArrayToString — should fire
    }
}

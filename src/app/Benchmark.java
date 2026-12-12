package app;

import core.HashTable;
import core.Sorter;

/**
 * Speed test for the proposal's performance comparison: linear search, binary search and
 * hash-table lookup on 1,000 / 10,000 / 50,000 generated place names.
 * The name looked for is the LAST one, which is the worst case for linear search.
 * Times depend on your computer: report what YOU measure, not numbers from anywhere else.
 */
public class Benchmark {

    public static String run() {
        int[] sizes = {1000, 10000, 50000};
        int reps = 200;     // each lookup is repeated, then averaged, because one lookup is too fast to time
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-8s | %-24s | %-24s | %-24s%n", "n", "Linear (cmp, ns)", "Binary (cmp, ns)", "Hash (cmp, ns)"));
        sb.append("---------+--------------------------+--------------------------+-------------------------\n");

        for (int n : sizes) {
            String[] names = new String[n];
            HashTable table = new HashTable(n / 2 + 1);
            for (int i = 0; i < n; i++) {
                names[i] = "Place" + String.format("%06d", i);   // zero-padded, so the array is already sorted
                table.put(names[i], i);
            }
            String target = names[n - 1];

            long t0 = System.nanoTime();
            for (int r = 0; r < reps; r++) Sorter.linearSearch(names, n, target);
            long linNs = (System.nanoTime() - t0) / reps;
            long linCmp = Sorter.getComparisons();

            t0 = System.nanoTime();
            for (int r = 0; r < reps; r++) Sorter.binarySearch(names, n, target);
            long binNs = (System.nanoTime() - t0) / reps;
            long binCmp = Sorter.getComparisons();

            t0 = System.nanoTime();
            for (int r = 0; r < reps; r++) table.get(target);
            long hashNs = (System.nanoTime() - t0) / reps;
            long hashCmp = table.getComparisons();

            sb.append(String.format("%-8d | %-24s | %-24s | %-24s%n", n,
                    linCmp + ", " + linNs, binCmp + ", " + binNs, hashCmp + ", " + hashNs));
        }
        sb.append("\ncmp = comparisons for one lookup, ns = average nanoseconds per lookup.");
        return sb.toString();
    }
}

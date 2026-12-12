package core;

/**
 * Searching and sorting on arrays of names. Every method counts its comparisons
 * so the algorithm report can show real numbers. Names are compared ignoring case.
 */
public class Sorter {
    private static long comparisons;

    public static long getComparisons() { return comparisons; }

    /** Linear search: check one by one. Returns the index or -1. Best O(1), worst O(n). */
    public static int linearSearch(String[] a, int n, String target) {
        comparisons = 0;
        for (int i = 0; i < n; i++) {
            comparisons++;
            if (a[i].equalsIgnoreCase(target)) return i;
        }
        return -1;
    }

    /** Insertion sort, in place: slide each name left into its place. Best O(n), worst O(n^2). */
    public static void insertionSort(String[] a, int n) {
        comparisons = 0;
        for (int i = 1; i < n; i++) {
            String key = a[i];
            int j = i - 1;
            while (j >= 0) {
                comparisons++;
                if (a[j].compareToIgnoreCase(key) > 0) {
                    a[j + 1] = a[j];    // shift the bigger name one step right
                    j--;
                } else {
                    break;
                }
            }
            a[j + 1] = key;
        }
    }

    /** Binary search on a SORTED array: halve the range each step. Returns the index or -1. O(log n). */
    public static int binarySearch(String[] a, int n, String target) {
        comparisons = 0;
        int lo = 0, hi = n - 1;
        while (lo <= hi) {
            int mid = (lo + hi) / 2;
            comparisons++;
            int c = a[mid].compareToIgnoreCase(target);
            if (c == 0) return mid;
            if (c < 0) lo = mid + 1;
            else hi = mid - 1;
        }
        return -1;
    }
}

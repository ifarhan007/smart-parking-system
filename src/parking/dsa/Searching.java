package parking.dsa;

import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Searching algorithms written by hand (slide 5, "Search & sort").
 *
 *   linearSearch   O(n)       works on any order; checks items one by one
 *   binarySearch   O(log n)   list must be sorted; halves the search range each step
 *
 * lastComparisons / lastTrace record what the most recent search did,
 * so the DSA Lab can show it step by step.
 */
public final class Searching {

    public static int lastComparisons;

    /** Each step of the last binary search: {low, mid, high}. */
    public static DynamicArray<int[]> lastTrace = new DynamicArray<>();

    private Searching() {
    }

    /** Returns the index of the first element that matches, or -1. */
    public static <T> int linearSearch(DynamicArray<T> list, Predicate<? super T> matches) {
        lastComparisons = 0;
        for (int i = 0; i < list.size(); i++) {
            lastComparisons++;
            if (matches.test(list.get(i))) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Classic binary search on a list sorted by keyOf. Returns the index, or -1.
     * mid is computed as low + (high - low) / 2 to avoid integer overflow.
     */
    public static <T, K extends Comparable<? super K>> int binarySearch(DynamicArray<T> sorted, K key,
                                                                        Function<? super T, ? extends K> keyOf) {
        lastComparisons = 0;
        lastTrace = new DynamicArray<>();
        int low = 0;
        int high = sorted.size() - 1;
        while (low <= high) {
            int mid = low + (high - low) / 2;
            lastTrace.add(new int[]{low, mid, high});
            lastComparisons++;
            int c = keyOf.apply(sorted.get(mid)).compareTo(key);
            if (c == 0) {
                return mid;
            } else if (c < 0) {
                low = mid + 1;      // key is in the right half
            } else {
                high = mid - 1;     // key is in the left half
            }
        }
        return -1;
    }
}

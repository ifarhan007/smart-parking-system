package parking.dsa;

import java.util.Comparator;

/**
 * Sorting algorithms written by hand (slide 5, "Search & sort").
 *
 *   mergeSort      O(n log n) always, stable      <- used by the app to sort bays and tables
 *   quickSort      O(n log n) average, O(n^2) worst, not stable
 *   insertionSort  O(n^2), stable, fast on tiny or nearly-sorted lists
 *
 * lastComparisons counts how many times two elements were compared in the most
 * recent sort, so the DSA Lab can show the difference between the algorithms.
 */
public final class Sorting {

    public static long lastComparisons;

    private Sorting() {
    }

    // ------------------------------------------------------------------
    // Merge sort
    // ------------------------------------------------------------------

    /**
     * 1. split the list in half, 2. sort each half (recursively), 3. merge the halves.
     * "<=" when merging keeps equal elements in their original order (stable).
     */
    @SuppressWarnings("unchecked")
    public static <T> void mergeSort(DynamicArray<T> list, Comparator<? super T> cmp) {
        lastComparisons = 0;
        Object[] a = toArray(list);
        Object[] temp = new Object[a.length];
        mergeSort(a, temp, 0, a.length - 1, (Comparator<Object>) cmp);
        writeBack(list, a);
    }

    private static void mergeSort(Object[] a, Object[] temp, int lo, int hi, Comparator<Object> cmp) {
        if (lo >= hi) {
            return;                                    // 0 or 1 element: already sorted
        }
        int mid = (lo + hi) >>> 1;
        mergeSort(a, temp, lo, mid, cmp);
        mergeSort(a, temp, mid + 1, hi, cmp);
        int i = lo;
        int j = mid + 1;
        int k = lo;
        while (i <= mid && j <= hi) {
            lastComparisons++;
            if (cmp.compare(a[i], a[j]) <= 0) {
                temp[k++] = a[i++];
            } else {
                temp[k++] = a[j++];
            }
        }
        while (i <= mid) {
            temp[k++] = a[i++];
        }
        while (j <= hi) {
            temp[k++] = a[j++];
        }
        for (k = lo; k <= hi; k++) {
            a[k] = temp[k];
        }
    }

    // ------------------------------------------------------------------
    // Quick sort
    // ------------------------------------------------------------------

    /** Picks the middle element as pivot, partitions smaller/larger around it, recurses. */
    @SuppressWarnings("unchecked")
    public static <T> void quickSort(DynamicArray<T> list, Comparator<? super T> cmp) {
        lastComparisons = 0;
        Object[] a = toArray(list);
        quickSort(a, 0, a.length - 1, (Comparator<Object>) cmp);
        writeBack(list, a);
    }

    private static void quickSort(Object[] a, int lo, int hi, Comparator<Object> cmp) {
        while (lo < hi) {
            Object pivot = a[(lo + hi) >>> 1];
            int i = lo;
            int j = hi;
            while (i <= j) {
                while (count() && cmp.compare(a[i], pivot) < 0) {
                    i++;
                }
                while (count() && cmp.compare(a[j], pivot) > 0) {
                    j--;
                }
                if (i <= j) {
                    Object t = a[i];
                    a[i] = a[j];
                    a[j] = t;
                    i++;
                    j--;
                }
            }
            // recurse into the smaller side first so the call stack stays O(log n)
            if (j - lo < hi - i) {
                quickSort(a, lo, j, cmp);
                lo = i;
            } else {
                quickSort(a, i, hi, cmp);
                hi = j;
            }
        }
    }

    private static boolean count() {
        lastComparisons++;
        return true;
    }

    // ------------------------------------------------------------------
    // Insertion sort
    // ------------------------------------------------------------------

    /** Takes each element and slides it left until the part before it is in order. */
    @SuppressWarnings("unchecked")
    public static <T> void insertionSort(DynamicArray<T> list, Comparator<? super T> cmp) {
        lastComparisons = 0;
        Object[] a = toArray(list);
        Comparator<Object> c = (Comparator<Object>) cmp;
        for (int i = 1; i < a.length; i++) {
            Object current = a[i];
            int j = i - 1;
            while (j >= 0) {
                lastComparisons++;
                if (c.compare(a[j], current) <= 0) {
                    break;
                }
                a[j + 1] = a[j];
                j--;
            }
            a[j + 1] = current;
        }
        writeBack(list, a);
    }

    // ------------------------------------------------------------------
    // Sorted insert - one step of insertion sort, O(n)
    // ------------------------------------------------------------------

    /** Puts item into an already-sorted list at its correct position. */
    public static <T> void insertSorted(DynamicArray<T> list, T item, Comparator<? super T> cmp) {
        int i = list.size();
        while (i > 0 && cmp.compare(list.get(i - 1), item) > 0) {
            i--;
        }
        list.add(i, item);
    }

    // ------------------------------------------------------------------

    private static <T> Object[] toArray(DynamicArray<T> list) {
        Object[] a = new Object[list.size()];
        for (int i = 0; i < a.length; i++) {
            a[i] = list.get(i);
        }
        return a;
    }

    @SuppressWarnings("unchecked")
    private static <T> void writeBack(DynamicArray<T> list, Object[] a) {
        for (int i = 0; i < a.length; i++) {
            list.set(i, (T) a[i]);
        }
    }
}

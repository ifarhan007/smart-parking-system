package parking.dsa;

import java.io.Serializable;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Our own resizable array (the idea behind java.util.ArrayList).
 *
 *   get / set / add at the end   O(1)   (add is O(1) amortised: the array doubles when full)
 *   add / remove in the middle    O(n)   (elements have to shift)
 *   indexOf / contains            O(n)   (linear search)
 *
 * Used for: the list of all bays, each bay's bookings, history, activity log.
 */
public class DynamicArray<T> implements Iterable<T>, Serializable {

    private static final long serialVersionUID = 1L;
    private static final int DEFAULT_CAPACITY = 8;

    private Object[] data;
    private int size;

    public DynamicArray() {
        this(DEFAULT_CAPACITY);
    }

    public DynamicArray(int capacity) {
        data = new Object[Math.max(1, capacity)];
    }

    /** Copy constructor - a new array holding the same elements. O(n). */
    public DynamicArray(DynamicArray<? extends T> other) {
        this(Math.max(DEFAULT_CAPACITY, other.size));
        for (int i = 0; i < other.size; i++) {
            data[i] = other.data[i];
        }
        size = other.size;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int capacity() {
        return data.length;
    }

    @SuppressWarnings("unchecked")
    public T get(int index) {
        checkIndex(index);
        return (T) data[index];
    }

    public void set(int index, T value) {
        checkIndex(index);
        data[index] = value;
    }

    /** Appends to the end. O(1) amortised. */
    public void add(T value) {
        ensureCapacity(size + 1);
        data[size++] = value;
    }

    /** Inserts at a position, shifting later elements right. O(n). */
    public void add(int index, T value) {
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Index " + index + ", size " + size);
        }
        ensureCapacity(size + 1);
        for (int i = size; i > index; i--) {
            data[i] = data[i - 1];
        }
        data[index] = value;
        size++;
    }

    /** Removes the element at a position, shifting later elements left. O(n). */
    @SuppressWarnings("unchecked")
    public T removeAt(int index) {
        checkIndex(index);
        T removed = (T) data[index];
        for (int i = index; i < size - 1; i++) {
            data[i] = data[i + 1];
        }
        data[--size] = null;     // let the garbage collector reclaim it
        return removed;
    }

    /** Removes the first element equal to value. Returns true if one was removed. O(n). */
    public boolean remove(T value) {
        int i = indexOf(value);
        if (i < 0) {
            return false;
        }
        removeAt(i);
        return true;
    }

    /** Linear search. O(n). */
    public int indexOf(T value) {
        for (int i = 0; i < size; i++) {
            if (value == null ? data[i] == null : value.equals(data[i])) {
                return i;
            }
        }
        return -1;
    }

    public boolean contains(T value) {
        return indexOf(value) >= 0;
    }

    public void clear() {
        for (int i = 0; i < size; i++) {
            data[i] = null;
        }
        size = 0;
    }

    /** Doubles the capacity when needed - the reason add() is O(1) on average. */
    private void ensureCapacity(int needed) {
        if (needed <= data.length) {
            return;
        }
        int newCapacity = Math.max(needed, data.length * 2);
        Object[] bigger = new Object[newCapacity];
        for (int i = 0; i < size; i++) {
            bigger[i] = data[i];
        }
        data = bigger;
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index " + index + ", size " + size);
        }
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            private int next = 0;

            @Override
            public boolean hasNext() {
                return next < size;
            }

            @Override
            @SuppressWarnings("unchecked")
            public T next() {
                if (next >= size) {
                    throw new NoSuchElementException();
                }
                return (T) data[next++];
            }
        };
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < size; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(data[i]);
        }
        return sb.append(']').toString();
    }
}

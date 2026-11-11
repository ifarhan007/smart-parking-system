package parking.dsa;

import java.io.Serializable;
import java.util.EmptyStackException;

/**
 * Our own LIFO stack on top of DynamicArray.
 *
 *   push / pop / peek   O(1)
 *
 * Used for: "Undo last bay change" - the most recent change is undone first.
 */
public class ArrayStack<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private final DynamicArray<T> items = new DynamicArray<>();

    public void push(T value) {
        items.add(value);
    }

    public T pop() {
        if (items.isEmpty()) {
            throw new EmptyStackException();
        }
        return items.removeAt(items.size() - 1);
    }

    public T peek() {
        return items.isEmpty() ? null : items.get(items.size() - 1);
    }

    public int size() {
        return items.size();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }
}

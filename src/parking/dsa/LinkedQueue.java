package parking.dsa;

import java.io.Serializable;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Our own FIFO queue built on a singly linked list (the idea behind java.util.Queue).
 *
 *   enqueue at the tail   O(1)
 *   dequeue at the head   O(1)
 *   peek                  O(1)
 *
 * Used for: the waiting list - the first driver to join is the first to get a bay.
 */
public class LinkedQueue<T> implements Iterable<T>, Serializable {

    private static final long serialVersionUID = 1L;

    private static final class Node<T> implements Serializable {
        private static final long serialVersionUID = 1L;
        final T value;
        Node<T> next;

        Node(T value) {
            this.value = value;
        }
    }

    private Node<T> head;   // front: next to be served
    private Node<T> tail;   // back: newest arrival
    private int size;

    /** Adds to the back of the queue. O(1). */
    public void enqueue(T value) {
        Node<T> node = new Node<>(value);
        if (tail == null) {
            head = node;
        } else {
            tail.next = node;
        }
        tail = node;
        size++;
    }

    /** Removes and returns the front of the queue. O(1). */
    public T dequeue() {
        if (head == null) {
            throw new NoSuchElementException("Queue is empty");
        }
        T value = head.value;
        head = head.next;
        if (head == null) {
            tail = null;
        }
        size--;
        return value;
    }

    /** Looks at the front without removing it. O(1). */
    public T peek() {
        return head == null ? null : head.value;
    }

    /** Removes a specific element (a driver leaving the queue). O(n). */
    public boolean remove(T value) {
        Node<T> previous = null;
        for (Node<T> n = head; n != null; previous = n, n = n.next) {
            if (n.value.equals(value)) {
                if (previous == null) {
                    head = n.next;
                } else {
                    previous.next = n.next;
                }
                if (n == tail) {
                    tail = previous;
                }
                size--;
                return true;
            }
        }
        return false;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            private Node<T> current = head;

            @Override
            public boolean hasNext() {
                return current != null;
            }

            @Override
            public T next() {
                if (current == null) {
                    throw new NoSuchElementException();
                }
                T value = current.value;
                current = current.next;
                return value;
            }
        };
    }
}

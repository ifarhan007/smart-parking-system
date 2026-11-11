package parking.dsa;

import java.io.Serializable;

/**
 * Our own hash table with separate chaining (the idea behind java.util.HashMap).
 *
 *   key -> hashCode() -> bucket index -> walk that bucket's linked chain
 *
 *   put / get / remove / containsKey   O(1) on average, O(n) worst case
 *
 * When size / capacity goes over the load factor (0.75) the table doubles and
 * every entry is re-hashed, which keeps the chains short.
 *
 * Used for: slot ID -> bay, plate -> vehicle, plate -> active session,
 * reservation ID -> reservation, username -> user.
 */
public class HashTable<K, V> implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final int DEFAULT_CAPACITY = 16;
    private static final double MAX_LOAD_FACTOR = 0.75;

    /** One entry in a bucket's chain. */
    private static final class Node<K, V> implements Serializable {
        private static final long serialVersionUID = 1L;
        final K key;
        V value;
        Node<K, V> next;

        Node(K key, V value, Node<K, V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private Node<K, V>[] buckets;
    private int size;

    /** How many chain nodes the last get/put/remove looked at (shown in the DSA Lab). */
    private transient int lastProbes;

    public HashTable() {
        this(DEFAULT_CAPACITY);
    }

    @SuppressWarnings("unchecked")
    public HashTable(int capacity) {
        buckets = (Node<K, V>[]) new Node<?, ?>[Math.max(4, capacity)];
    }

    /** Spreads the hash bits, then maps the hash onto a bucket index. */
    private int indexFor(Object key, int capacity) {
        int h = key.hashCode();
        h ^= (h >>> 16);                 // mix high bits into low bits
        return (h & 0x7fffffff) % capacity;
    }

    /** Adds or replaces. Returns the old value, or null. */
    public V put(K key, V value) {
        if (key == null) {
            throw new IllegalArgumentException("Key cannot be null");
        }
        int index = indexFor(key, buckets.length);
        lastProbes = 0;
        for (Node<K, V> n = buckets[index]; n != null; n = n.next) {
            lastProbes++;
            if (n.key.equals(key)) {
                V old = n.value;
                n.value = value;
                return old;
            }
        }
        buckets[index] = new Node<>(key, value, buckets[index]);   // insert at the head of the chain
        size++;
        if ((double) size / buckets.length > MAX_LOAD_FACTOR) {
            resize(buckets.length * 2);
        }
        return null;
    }

    public V get(Object key) {
        lastProbes = 0;
        if (key == null) {
            return null;
        }
        for (Node<K, V> n = buckets[indexFor(key, buckets.length)]; n != null; n = n.next) {
            lastProbes++;
            if (n.key.equals(key)) {
                return n.value;
            }
        }
        return null;
    }

    public boolean containsKey(Object key) {
        return get(key) != null;
    }

    /** Removes the key. Returns its value, or null if it was not there. */
    public V remove(Object key) {
        lastProbes = 0;
        if (key == null) {
            return null;
        }
        int index = indexFor(key, buckets.length);
        Node<K, V> previous = null;
        for (Node<K, V> n = buckets[index]; n != null; previous = n, n = n.next) {
            lastProbes++;
            if (n.key.equals(key)) {
                if (previous == null) {
                    buckets[index] = n.next;
                } else {
                    previous.next = n.next;
                }
                size--;
                return n.value;
            }
        }
        return null;
    }

    /** Doubles the table and re-hashes every entry. O(n). */
    @SuppressWarnings("unchecked")
    private void resize(int newCapacity) {
        Node<K, V>[] old = buckets;
        buckets = (Node<K, V>[]) new Node<?, ?>[newCapacity];
        for (Node<K, V> head : old) {
            for (Node<K, V> n = head; n != null; n = n.next) {
                int index = indexFor(n.key, newCapacity);
                buckets[index] = new Node<>(n.key, n.value, buckets[index]);
            }
        }
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        for (int i = 0; i < buckets.length; i++) {
            buckets[i] = null;
        }
        size = 0;
    }

    public DynamicArray<K> keys() {
        DynamicArray<K> result = new DynamicArray<>(Math.max(1, size));
        for (Node<K, V> head : buckets) {
            for (Node<K, V> n = head; n != null; n = n.next) {
                result.add(n.key);
            }
        }
        return result;
    }

    public DynamicArray<V> values() {
        DynamicArray<V> result = new DynamicArray<>(Math.max(1, size));
        for (Node<K, V> head : buckets) {
            for (Node<K, V> n = head; n != null; n = n.next) {
                result.add(n.value);
            }
        }
        return result;
    }

    // ----- numbers for the DSA Lab visualisation -----

    public int capacity() {
        return buckets.length;
    }

    public int chainLength(int bucket) {
        int count = 0;
        for (Node<K, V> n = buckets[bucket]; n != null; n = n.next) {
            count++;
        }
        return count;
    }

    /** Keys stored in one bucket, in chain order (for the visualisation). */
    public DynamicArray<K> keysInBucket(int bucket) {
        DynamicArray<K> keys = new DynamicArray<>();
        for (Node<K, V> n = buckets[bucket]; n != null; n = n.next) {
            keys.add(n.key);
        }
        return keys;
    }

    public int longestChain() {
        int longest = 0;
        for (int i = 0; i < buckets.length; i++) {
            longest = Math.max(longest, chainLength(i));
        }
        return longest;
    }

    public int usedBuckets() {
        int used = 0;
        for (Node<K, V> head : buckets) {
            if (head != null) {
                used++;
            }
        }
        return used;
    }

    public double loadFactor() {
        return (double) size / buckets.length;
    }

    /** Bucket index a key would go to (for the visualisation). */
    public int bucketOf(Object key) {
        return indexFor(key, buckets.length);
    }

    public int getLastProbes() {
        return lastProbes;
    }
}

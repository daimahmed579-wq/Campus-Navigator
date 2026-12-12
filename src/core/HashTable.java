package core;

/**
 * A hash table with chaining: place name -> place id.
 * The name is turned into a number (hash), the number picks a bucket,
 * and each bucket is a short linked list. Names are not case sensitive.
 * Average lookup O(1); worst case O(n) if everything lands in one bucket.
 */
public class HashTable {
    private static class Node {
        final String key;
        int value;
        Node next;
        Node(String key, int value) { this.key = key; this.value = value; }
    }

    private Node[] buckets;
    private int size;
    private int comparisons;   // how many names were compared in the last operation

    public HashTable(int capacity) {
        buckets = new Node[Math.max(capacity, 7)];
    }

    /** Hash function: polynomial on the lower-case characters, then % table length. */
    private int indexFor(String key, int length) {
        String k = key.toLowerCase();
        long h = 0;
        for (int i = 0; i < k.length(); i++) {
            h = (h * 31 + k.charAt(i)) % length;
        }
        return (int) h;
    }

    /** Add a name, or change its id if the name is already there. */
    public void put(String key, int value) {
        comparisons = 0;
        int i = indexFor(key, buckets.length);
        for (Node n = buckets[i]; n != null; n = n.next) {
            comparisons++;
            if (n.key.equalsIgnoreCase(key)) {
                n.value = value;
                return;
            }
        }
        Node node = new Node(key, value);
        node.next = buckets[i];      // insert at the head of the chain
        buckets[i] = node;
        size++;
        if (size > 2 * buckets.length) rehash();   // chains are getting long: make more buckets
    }

    /** Id for a name, or -1 if the name is not in the table. */
    public int get(String key) {
        comparisons = 0;
        int i = indexFor(key, buckets.length);
        for (Node n = buckets[i]; n != null; n = n.next) {
            comparisons++;
            if (n.key.equalsIgnoreCase(key)) return n.value;
        }
        return -1;
    }

    /** Remove a name. Returns true if it was there. */
    public boolean remove(String key) {
        int i = indexFor(key, buckets.length);
        Node prev = null;
        for (Node n = buckets[i]; n != null; prev = n, n = n.next) {
            if (n.key.equalsIgnoreCase(key)) {
                if (prev == null) buckets[i] = n.next;
                else prev.next = n.next;
                size--;
                return true;
            }
        }
        return false;
    }

    public int size() { return size; }
    public int getComparisons() { return comparisons; }

    /** Rehashing: double the buckets and place every node again (positions change with the length). */
    private void rehash() {
        Node[] old = buckets;
        buckets = new Node[old.length * 2 + 1];
        for (Node head : old) {
            Node n = head;
            while (n != null) {
                Node following = n.next;
                int i = indexFor(n.key, buckets.length);
                n.next = buckets[i];
                buckets[i] = n;
                n = following;
            }
        }
    }
}

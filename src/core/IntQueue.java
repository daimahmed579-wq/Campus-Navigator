package core;

/**
 * A queue of whole numbers (place ids), first in, first out.
 * Built on a circular array: the "front" moves forward and wraps around,
 * so no space is wasted. It grows when full. Used by BFS.
 */
public class IntQueue {
    private int[] data;
    private int front;   // index of the first item
    private int count;   // how many items are stored

    public IntQueue(int capacity) {
        data = new int[Math.max(capacity, 4)];
    }

    /** Add at the back. O(1) (amortised). */
    public void enqueue(int x) {
        if (count == data.length) grow();
        data[(front + count) % data.length] = x;
        count++;
    }

    /** Remove from the front. Returns -1 if the queue is empty (ids are never negative). O(1). */
    public int dequeue() {
        if (count == 0) return -1;
        int x = data[front];
        front = (front + 1) % data.length;
        count--;
        return x;
    }

    public boolean isEmpty() { return count == 0; }
    public int size() { return count; }

    private void grow() {
        int[] bigger = new int[data.length * 2];
        for (int i = 0; i < count; i++) {
            bigger[i] = data[(front + i) % data.length];   // copy in order, starting from the front
        }
        data = bigger;
        front = 0;
    }
}

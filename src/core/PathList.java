package core;

/**
 * A singly linked list of Path nodes (the neighbours of one place).
 * New roads are added at the head, so add is O(1).
 */
public class PathList {
    private Path head;
    private int size;

    /** Add a road at the front of the list. O(1). */
    void add(int destination, double distance) {
        Path p = new Path(destination, distance);
        p.next = head;
        head = p;
        size++;
    }

    /** Remove the first road to 'destination'. Returns its distance, or -1 if there is none. O(n). */
    double removeFirst(int destination) {
        Path prev = null;
        Path cur = head;
        while (cur != null) {
            if (cur.destination == destination) {
                double d = cur.distance;
                if (prev == null) head = cur.next;      // removing the first node
                else prev.next = cur.next;              // skip over the node
                size--;
                return d;
            }
            prev = cur;
            cur = cur.next;
        }
        return -1;
    }

    /** Shortest distance among the roads to 'destination' (two roads can join the same pair). -1 if none. */
    double shortest(int destination) {
        double best = -1;
        for (Path p = head; p != null; p = p.next) {
            if (p.destination == destination && (best < 0 || p.distance < best)) {
                best = p.distance;
            }
        }
        return best;
    }

    void clear() {
        head = null;
        size = 0;
    }

    public Path getHead() { return head; }
    public int size() { return size; }
}

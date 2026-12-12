package core;

/**
 * A note of ONE change, with everything needed to reverse it.
 * It is also a node of the undo stack (see UndoStack).
 */
public class UndoRecord {
    static final int ADD_LOCATION = 1;
    static final int ADD_PATH = 2;
    static final int REMOVE_PATH = 3;
    static final int REMOVE_LOCATION = 4;

    final int type;
    final int a, b;            // place ids involved (b is -1 when not used)
    final double distance;     // for path changes
    final int[] nbrs;          // for REMOVE_LOCATION: the neighbours the place had
    final double[] dists;      // ...and the distance to each
    UndoRecord next;           // link to the record below in the stack

    UndoRecord(int type, int a, int b, double distance, int[] nbrs, double[] dists) {
        this.type = type;
        this.a = a;
        this.b = b;
        this.distance = distance;
        this.nbrs = nbrs;
        this.dists = dists;
    }
}

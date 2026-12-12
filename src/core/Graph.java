package core;

/**
 * The campus as a graph (adjacency list): every place keeps a linked list of its neighbours.
 * Paths are two-way, so each path is stored twice (once at each end).
 * Space O(V + E). Deleted places are only switched off, so ids never change.
 */
public class Graph {
    private Location[] locs = new Location[16];
    private int count;      // how many ids have been used (including deleted places)

    /** Add a place. O(1) (amortised). Returns its id. */
    int addLocation(String name, int x, int y) {
        if (count == locs.length) {
            Location[] bigger = new Location[count * 2];
            for (int i = 0; i < count; i++) bigger[i] = locs[i];
            locs = bigger;
        }
        locs[count] = new Location(count, name, x, y);
        return count++;
    }

    public int size() { return count; }
    public Location get(int id) { return locs[id]; }
    public boolean isActive(int id) { return id >= 0 && id < count && locs[id].active; }

    int activeCount() {
        int c = 0;
        for (int i = 0; i < count; i++) if (locs[i].active) c++;
        return c;
    }

    /** Add a two-way path. O(1). */
    void addPath(int a, int b, double d) {
        locs[a].paths.add(b, d);
        locs[b].paths.add(a, d);
    }

    /** Remove one path between a and b. Returns its distance, or -1 if there is none. */
    double removePath(int a, int b) {
        double d = locs[a].paths.removeFirst(b);
        if (d < 0) return -1;
        locs[b].paths.removeFirst(a);   // both lists add at the head, so the first match is the same path
        return d;
    }

    /** Shortest distance among the paths between a and b, or -1 if none. */
    double edgeDistance(int a, int b) {
        return locs[a].paths.shortest(b);
    }

    /** Switch a place off and cut all its paths. The record lets undo bring everything back. */
    UndoRecord removeLocation(int id) {
        Location l = locs[id];
        int n = l.paths.size();
        int[] nb = new int[n];
        double[] ds = new double[n];
        int k = 0;
        for (Path p = l.paths.getHead(); p != null; p = p.getNext()) {
            nb[k] = p.destination;
            ds[k] = p.distance;
            k++;
        }
        for (int i = 0; i < n; i++) locs[nb[i]].paths.removeFirst(id);
        l.paths.clear();
        l.active = false;
        return new UndoRecord(UndoRecord.REMOVE_LOCATION, id, -1, 0, nb, ds);
    }

    /** Undo of removeLocation: switch the place on and put its paths back. */
    void restoreLocation(UndoRecord r) {
        locs[r.a].active = true;
        for (int i = 0; i < r.nbrs.length; i++) addPath(r.a, r.nbrs[i], r.dists[i]);
    }

    /** Every path once, as {idA, idB, distance}. */
    double[][] edges() {
        int total = 0;
        for (int i = 0; i < count; i++) {
            if (!locs[i].active) continue;
            for (Path p = locs[i].paths.getHead(); p != null; p = p.getNext()) {
                if (p.destination > i) total++;
            }
        }
        double[][] e = new double[total][3];
        int k = 0;
        for (int i = 0; i < count; i++) {
            if (!locs[i].active) continue;
            for (Path p = locs[i].paths.getHead(); p != null; p = p.getNext()) {
                if (p.destination > i) {
                    e[k][0] = i;
                    e[k][1] = p.destination;
                    e[k][2] = p.distance;
                    k++;
                }
            }
        }
        return e;
    }
}

package core;

/**
 * The one door to the whole system. The console menu (app.Main) and the GUI (gui.CampusGUI)
 * only call the methods of this class, so the logic is never mixed with the screen.
 * Methods that change data return null on success, or a message that says what was wrong.
 */
public class Campus {
    public static final String DEFAULT_FILE = "campus_data.txt";

    private Graph graph = new Graph();
    private HashTable index = new HashTable(31);        // name -> id
    private UndoStack undoStack = new UndoStack();
    private String lastReport = "No operation yet.";

    // ---------------------------------------------------------------- files
    public String load(String filename) {
        Graph g = new Graph();
        HashTable h = new HashTable(31);
        String msg = FileHandler.load(filename, g, h);
        if (msg.startsWith("ERROR")) return msg;        // keep the old data if the file could not be read
        graph = g;
        index = h;
        undoStack = new UndoStack();
        lastReport = "Data loaded from " + filename + ".";
        return msg;
    }

    public String save(String filename) {
        return FileHandler.save(filename, graph);
    }

    // ------------------------------------------------------- changing data
    public String addLocation(String name, int x, int y) {
        name = (name == null) ? "" : name.trim();
        if (name.isEmpty()) return "The name cannot be empty.";
        if (name.indexOf(',') >= 0) return "The name cannot contain a comma.";
        if (index.get(name) >= 0) return "A place called '" + name + "' already exists.";
        int id = graph.addLocation(name, x, y);
        index.put(name, id);
        undoStack.push(new UndoRecord(UndoRecord.ADD_LOCATION, id, -1, 0, null, null));
        return null;
    }

    /** Add a place at a default spot on the map. */
    public String addLocation(String name) {
        int k = graph.size() % 8;
        return addLocation(name, 560 + k * 25, 330 + k * 25);
    }

    public String addPath(String from, String to, double distance) {
        int a = index.get(from.trim());
        int b = index.get(to.trim());
        if (a < 0) return "Unknown place: " + from;
        if (b < 0) return "Unknown place: " + to;
        if (a == b) return "A path must join two different places.";
        if (!(distance > 0)) return "The distance must be more than 0.";
        graph.addPath(a, b, distance);
        undoStack.push(new UndoRecord(UndoRecord.ADD_PATH, a, b, distance, null, null));
        return null;
    }

    public String removePath(String from, String to) {
        int a = index.get(from.trim());
        int b = index.get(to.trim());
        if (a < 0) return "Unknown place: " + from;
        if (b < 0) return "Unknown place: " + to;
        double d = graph.removePath(a, b);
        if (d < 0) return "There is no path between " + from.trim() + " and " + to.trim() + ".";
        undoStack.push(new UndoRecord(UndoRecord.REMOVE_PATH, a, b, d, null, null));
        return null;
    }

    public String removeLocation(String name) {
        int id = index.get(name.trim());
        if (id < 0) return "Unknown place: " + name;
        UndoRecord r = graph.removeLocation(id);
        index.remove(name.trim());
        undoStack.push(r);
        return null;
    }

    /** Reverse the most recent change. Returns a message about what was undone. */
    public String undo() {
        UndoRecord r = undoStack.pop();
        if (r == null) return "Nothing to undo.";
        switch (r.type) {
            case UndoRecord.ADD_LOCATION: {
                String name = graph.get(r.a).getName();
                graph.removeLocation(r.a);
                index.remove(name);
                return "Undone: adding place " + name + ".";
            }
            case UndoRecord.ADD_PATH:
                graph.removePath(r.a, r.b);
                return "Undone: adding the path " + nameOf(r.a) + " - " + nameOf(r.b) + ".";
            case UndoRecord.REMOVE_PATH:
                graph.addPath(r.a, r.b, r.distance);
                return "Undone: deleting the path " + nameOf(r.a) + " - " + nameOf(r.b) + ".";
            default: {   // REMOVE_LOCATION
                graph.restoreLocation(r);
                index.put(nameOf(r.a), r.a);
                return "Undone: deleting place " + nameOf(r.a) + ".";
            }
        }
    }

    // ------------------------------------------------------ searching, sorting
    public int lookup(String name) {
        int id = index.get(name.trim());
        lastReport = "Hash table lookup of '" + name.trim() + "': " + index.getComparisons()
                   + " comparison(s), " + (id >= 0 ? "found." : "not found.");
        return id;
    }

    /** Names of all places, A to Z, using insertion sort. */
    public String[] sortedNames() {
        String[] a = activeNames();
        Sorter.insertionSort(a, a.length);
        lastReport = "Insertion sort of " + a.length + " names: " + Sorter.getComparisons() + " comparisons.";
        return a;
    }

    /** Look for one name with the three methods and report how many comparisons each one needed. */
    public String compareLookups(String name) {
        name = name.trim();
        String[] unsorted = activeNames();
        int n = unsorted.length;
        int li = Sorter.linearSearch(unsorted, n, name);
        long lc = Sorter.getComparisons();
        String[] sorted = activeNames();
        Sorter.insertionSort(sorted, n);
        int bi = Sorter.binarySearch(sorted, n, name);
        long bc = Sorter.getComparisons();
        int hi = index.get(name);
        int hc = index.getComparisons();
        String text = "Looking for '" + name + "' among " + n + " places:\n"
                + "  Linear search : " + lc + " comparison(s), " + (li >= 0 ? "found" : "not found") + "\n"
                + "  Binary search : " + bc + " comparison(s), " + (bi >= 0 ? "found" : "not found") + " (on the sorted list)\n"
                + "  Hash table    : " + hc + " comparison(s), " + (hi >= 0 ? "found" : "not found");
        lastReport = text;
        return text;
    }

    // ------------------------------------------------------------ routing
    public RouteResult route(String from, String to) {
        int a = index.get(from.trim());
        int b = index.get(to.trim());
        if (a < 0 || b < 0) {
            RouteResult r = new RouteResult();
            r.error = "Unknown place: " + (a < 0 ? from : to);
            return r;
        }
        RouteResult r = Routing.bfs(graph, a, b);
        lastReport = "BFS from " + from.trim() + " to " + to.trim() + ": touched " + r.visited
                   + " place(s), " + r.steps + " steps.";
        return r;
    }

    public String describe(RouteResult r) {
        if (r.error != null) return r.error;
        if (!r.found) return "No route exists between these places.";
        StringBuilder sb = new StringBuilder("Route: ");
        for (int i = 0; i < r.path.length; i++) {
            if (i > 0) sb.append(" -> ");
            sb.append(nameOf(r.path[i]));
        }
        sb.append("\nHops: ").append(r.hops).append("   Distance: ").append(String.format("%.2f", r.distance)).append(" m");
        sb.append("\n(BFS finds the fewest hops, which is not always the shortest distance.)");
        return sb.toString();
    }

    /** Places reachable from a start place, in DFS order. Null if the place is unknown. */
    public int[] explore(String start) {
        int s = index.get(start.trim());
        if (s < 0) return null;
        int[] order = Routing.dfs(graph, s);
        lastReport = "DFS from " + start.trim() + ": reached " + order.length + " place(s), "
                   + Routing.getLastDfsSteps() + " steps.";
        return order;
    }

    // ------------------------------------------------------------ info for screens
    public String report() { return lastReport; }
    public int idOf(String name) { return index.get(name.trim()); }
    public String nameOf(int id) { return graph.get(id).getName(); }
    public int locationCount() { return graph.size(); }
    public boolean isActive(int id) { return graph.isActive(id); }
    public int xOf(int id) { return graph.get(id).getX(); }
    public int yOf(int id) { return graph.get(id).getY(); }
    public double[][] edges() { return graph.edges(); }
    public int placeCount() { return graph.activeCount(); }
    public int pathCount() { return graph.edges().length; }

    private String[] activeNames() {
        String[] a = new String[graph.activeCount()];
        int k = 0;
        for (int i = 0; i < graph.size(); i++) {
            if (graph.isActive(i)) a[k++] = graph.get(i).getName();
        }
        return a;
    }
}

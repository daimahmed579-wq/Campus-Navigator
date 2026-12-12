package core;

/**
 * One place on campus: a "card" with an id, a name, a map position
 * and a list of neighbours (the paths that start here).
 */
public class Location {
    final int id;
    final String name;
    final int x, y;                 // schematic map position, used only by the GUI
    boolean active = true;          // false after the place is deleted, so ids never change
    final PathList paths = new PathList();

    Location(int id, String name, int x, int y) {
        this.id = id;
        this.name = name;
        this.x = x;
        this.y = y;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public int getX() { return x; }
    public int getY() { return y; }
    public boolean isActive() { return active; }
    public PathList getPaths() { return paths; }
}

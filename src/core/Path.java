package core;

/**
 * One road leading to a neighbour: where it goes and how far (metres).
 * It is also a node of a singly linked list (see PathList), so it has a "next" link.
 */
public class Path {
    final int destination;   // id of the place this road leads to
    final double distance;   // metres
    Path next;               // next road in the same place's list

    Path(int destination, double distance) {
        this.destination = destination;
        this.distance = distance;
    }

    public int getDestination() { return destination; }
    public double getDistance() { return distance; }
    public Path getNext() { return next; }
}

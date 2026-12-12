package core;

/** The answer of a route search. */
public class RouteResult {
    public boolean found;
    public String error;        // set when the question itself was wrong (unknown place)
    public int[] path;          // place ids from start to destination
    public int hops;            // number of paths walked
    public double distance;     // total metres
    public int visited;         // how many places the search touched
    public int steps;           // basic steps done (places taken out + paths looked at)
}

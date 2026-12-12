package core;

/**
 * Route finding on the Graph.
 * Finds the shortest-distance path (Dijkstra) so routes go through the shorter
 * internal campus walkways instead of long outer gate-to-gate perimeter roads,
 * and DFS for exploring all reachable places.
 */
public class Routing {
    private static int lastDfsSteps;

    public static int getLastDfsSteps() { return lastDfsSteps; }

    public static RouteResult bfs(Graph g, int from, int to) {
        RouteResult r = new RouteResult();
        int n = g.size();
        double[] dist = new double[n];
        boolean[] settled = new boolean[n];
        int[] parent = new int[n];
        for (int i = 0; i < n; i++) {
            dist[i] = Double.POSITIVE_INFINITY;
            parent[i] = -1;
        }
        dist[from] = 0.0;
        int visited = 0;
        int steps = 0;

        for (int iter = 0; iter < n; iter++) {
            int u = -1;
            double best = Double.POSITIVE_INFINITY;
            for (int i = 0; i < n; i++) {
                steps++;
                if (!settled[i] && dist[i] < best) {
                    best = dist[i];
                    u = i;
                }
            }
            if (u == -1) break;
            settled[u] = true;
            visited++;
            if (u == to) break;

            for (Path p = g.get(u).getPaths().getHead(); p != null; p = p.getNext()) {
                steps++;
                int v = p.getDestination();
                if (!settled[v]) {
                    double nd = dist[u] + p.getDistance();
                    if (nd < dist[v]) {
                        dist[v] = nd;
                        parent[v] = u;
                    }
                }
            }
        }

        r.visited = visited;
        r.steps = steps;
        if (parent[to] == -1 && to != from) {
            r.found = false;
            return r;
        }

        int len = 1;
        for (int v = to; v != from; v = parent[v]) len++;
        int[] path = new int[len];
        int cur = to;
        for (int i = len - 1; i >= 0; i--) {
            path[i] = cur;
            cur = parent[cur];
        }

        r.found = true;
        r.path = path;
        r.hops = len - 1;
        r.distance = dist[to];
        return r;
    }

    /** All places reachable from 'start', in the order DFS visits them. */
    public static int[] dfs(Graph g, int start) {
        int n = g.size();
        boolean[] seen = new boolean[n];
        int[] order = new int[n];
        int count = 0;
        int steps = 0;

        IntStack stack = new IntStack();
        stack.push(start);
        while (!stack.isEmpty()) {
            int u = stack.pop();
            steps++;
            if (seen[u]) continue;
            seen[u] = true;
            order[count++] = u;
            for (Path p = g.get(u).getPaths().getHead(); p != null; p = p.getNext()) {
                steps++;
                if (!seen[p.getDestination()]) stack.push(p.getDestination());
            }
        }
        lastDfsSteps = steps;

        int[] result = new int[count];
        for (int i = 0; i < count; i++) result[i] = order[i];
        return result;
    }
}

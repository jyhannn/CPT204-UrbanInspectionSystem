package graph;

import model.Edge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;

public final class Dijkstra {

    private Dijkstra() {
    }

    /**
     * Dijkstra's algorithm for non-negative weighted edges.
     * Time complexity: O((V + E) log V), space: O(V).
     */
    public static ShortestPathResult shortestPath(Graph graph,
                                                  String start,
                                                  String end) {
        Objects.requireNonNull(graph, "graph");
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");

        if (!graph.hasVertex(start) || !graph.hasVertex(end)) {
            return ShortestPathResult.unreachable(start, end);
        }

        if (start.equals(end)) {
            return ShortestPathResult.of(0.0,
                    Collections.singletonList(start));
        }

        Map<String, Double> dist = new HashMap<>();
        Map<String, String> prev = new HashMap<>();

        for (String v : graph.vertices()) {
            dist.put(v, Double.POSITIVE_INFINITY);
        }
        dist.put(start, 0.0);

        PriorityQueue<PqNode> pq = new PriorityQueue<>();
        pq.add(new PqNode(start, 0.0));

        while (!pq.isEmpty()) {

            PqNode current = pq.poll();
            String u = current.vertex;
            double dU = current.distance;

            if (dU > dist.get(u)) {
                continue;
            }

            if (u.equals(end)) {
                break;
            }

            for (Edge e : graph.neighbours(u)) {
                String v = e.getTo();
                double cand = dU + e.getWeight();
                if (cand < dist.getOrDefault(v, Double.POSITIVE_INFINITY)) {
                    dist.put(v, cand);
                    prev.put(v, u);
                    pq.add(new PqNode(v, cand));
                }
            }
        }

        if (dist.get(end) == null || Double.isInfinite(dist.get(end))) {
            return ShortestPathResult.unreachable(start, end);
        }

        List<String> path = new ArrayList<>();
        String at = end;
        while (at != null) {
            path.add(at);
            if (at.equals(start)) {
                break;
            }
            at = prev.get(at);
        }

        if (!path.get(path.size() - 1).equals(start)) {
            return ShortestPathResult.unreachable(start, end);
        }

        Collections.reverse(path);

        return ShortestPathResult.of(dist.get(end), path);
    }

    private static final class PqNode implements Comparable<PqNode> {

        private final String vertex;
        private final double distance;

        PqNode(String vertex, double distance) {
            this.vertex = vertex;
            this.distance = distance;
        }

        @Override
        public int compareTo(PqNode o) {
            int cmp = Double.compare(this.distance, o.distance);
            if (cmp != 0) {
                return cmp;
            }
            return this.vertex.compareTo(o.vertex);
        }
    }
}

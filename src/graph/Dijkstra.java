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

        return shortestPath(graph, start, end, null);
    }

    public static ShortestPathResult shortestPath(Graph graph,

                                                  String start,
                                                  String end,
                                                  SearchMetrics metrics) {

        Objects.requireNonNull(graph, "graph");
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");

        long t0 = System.nanoTime();

        if (!graph.hasVertex(start) || !graph.hasVertex(end)) {

            markElapsed(metrics, t0);

            return ShortestPathResult.unreachable(start, end);
        }

        if (start.equals(end)) {

            markElapsed(metrics, t0);

            heapInsert(metrics);
            heapPoll(metrics);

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

        heapInsert(metrics);

        while (!pq.isEmpty()) {

            PqNode current = pq.poll();

            heapPoll(metrics);

            String u = current.vertex;

            double dU = current.distance;

            if (dU > dist.get(u)) {

                continue;
            }

            if (u.equals(end)) {

                break;
            }

            for (Edge e : graph.neighbours(u)) {

                relaxTry(metrics);

                String vId = e.getTo();

                double cand = dU + e.getWeight();

                if (cand < dist.getOrDefault(vId, Double.POSITIVE_INFINITY)) {

                    dist.put(vId, cand);

                    prev.put(vId, u);

                    pq.add(new PqNode(vId, cand));

                    heapInsert(metrics);
                }

            }

        }

        markElapsed(metrics, t0);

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

    private static void relaxTry(SearchMetrics metrics) {

        if (metrics != null) {

            metrics.relaxAttempts++;

        }

    }

    private static void heapInsert(SearchMetrics metrics) {

        if (metrics != null) {

            metrics.heapInsertions++;

        }

    }

    private static void heapPoll(SearchMetrics metrics) {

        if (metrics != null) {

            metrics.priorityQueuePolls++;

        }

    }

    private static void markElapsed(SearchMetrics metrics, long t0) {

        if (metrics != null) {

            metrics.elapsedNanosAlgorithm = System.nanoTime() - t0;

        }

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

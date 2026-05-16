package graph;

import graph.layout.PlanarPoint;
import graph.layout.SyntheticLayout;
import model.Edge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;

/**
 * A* on non‑negative graphs. Uses planar coordinates ({@link PlanarPoint}) and
 * h(u)=α·d_Euclidean(u,goal); with α=min_e(w/Euclid(uv)) chosen by
 * {@link SyntheticLayout#scalingFactor(Graph, Map)}, this heuristic is admissible
 * (straight-line underestimates routed distance up to scaling).
 */
public final class AStar {

    private AStar() {
    }

    public static ShortestPathResult shortestPath(Graph graph,
                                                  String start,
                                                  String end,
                                                  Map<String, PlanarPoint> coords) {

        double alpha = SyntheticLayout.scalingFactor(graph, coords);
        return shortestPath(graph, start, end, coords, alpha, null);
    }

    public static ShortestPathResult shortestPath(Graph graph,
                                                  String start,
                                                  String end,
                                                  Map<String, PlanarPoint> coords,
                                                  SearchMetrics metrics) {

        double alpha = SyntheticLayout.scalingFactor(graph, coords);
        return shortestPath(graph, start, end, coords, alpha, metrics);
    }

    public static ShortestPathResult shortestPath(Graph graph,
                                                  String start,
                                                  String end,
                                                  Map<String, PlanarPoint> coords,
                                                  double alpha,
                                                  SearchMetrics metrics) {

        Objects.requireNonNull(coords, "coords");

        long t0 = System.nanoTime();

        if (!graph.hasVertex(start) || !graph.hasVertex(end)) {
            markElapsed(metrics, t0);

            return ShortestPathResult.unreachable(start, end);
        }

        PlanarPoint gPos = coords.get(end);

        if (gPos == null) {
            throw new IllegalArgumentException("Missing planar coordinate for goal: " + end);
        }

        if (start.equals(end)) {
            markElapsed(metrics, t0);

            trackInsert(metrics);

            trackPoll(metrics);

            return ShortestPathResult.of(0.0, Collections.singletonList(start));
        }

        Map<String, Double> gScore = new HashMap<>();
        Map<String, String> prev = new HashMap<>();

        for (String v : graph.vertices()) {
            gScore.put(v, Double.POSITIVE_INFINITY);
        }

        gScore.put(start, 0.0);

        PriorityQueue<AStarNode> open = new PriorityQueue<>();
        double fStart = heuristic(start, coords, gPos, alpha);

        noteInsert(open, metrics, new AStarNode(start, fStart, 0.0));

        while (!open.isEmpty()) {

            AStarNode cur = open.poll();

            poll(metrics);

            String u = cur.vertex;
            double gU = gScore.get(u);

            if (gU != cur.g) {
                continue;
            }

            if (u.equals(end)) {

                break;
            }

            for (Edge e : graph.neighbours(u)) {

                String vId = e.getTo();

                relaxTry(metrics);

                double tentative = gU + e.getWeight();

                Double old = gScore.get(vId);

                if (!(tentative < old)) {
                    continue;
                }

                gScore.put(vId, tentative);
                prev.put(vId, u);

                double hv = heuristic(vId, coords, gPos, alpha);

                noteInsert(open, metrics, new AStarNode(vId, tentative + hv, tentative));
            }
        }

        markElapsed(metrics, t0);

        double goalCost =
                gScore.getOrDefault(end, Double.POSITIVE_INFINITY);

        if (!Double.isFinite(goalCost)) {

            return ShortestPathResult.unreachable(start, end);
        }

        List<String> path = reconstruct(prev, start, end);

        if (path.isEmpty()) {

            return ShortestPathResult.unreachable(start, end);
        }

        return ShortestPathResult.of(goalCost, path);
    }

    private static List<String> reconstruct(Map<String, String> prev,
                                            String start,
                                            String end) {

        List<String> path = new ArrayList<>();

        String at = end;

        while (at != null) {

            path.add(at);

            if (at.equals(start)) {
                break;
            }

            at = prev.get(at);
        }

        if (path.isEmpty()) {

            return Collections.emptyList();
        }

        if (!path.get(path.size() - 1).equals(start)) {

            return Collections.emptyList();
        }

        Collections.reverse(path);

        return path;
    }

    private static double heuristic(String node,
                                   Map<String, PlanarPoint> coords,
                                   PlanarPoint goalPos,
                                   double alpha) {

        PlanarPoint p = coords.get(node);

        if (p == null) {

            return 0.0;
        }

        return alpha * PlanarPoint.distance(p, goalPos);
    }

    private static void noteInsert(PriorityQueue<AStarNode> pq,
                                   SearchMetrics metrics,
                                   AStarNode node) {

        pq.add(node);

        if (metrics != null) {

            metrics.heapInsertions++;
        }
    }

    private static void poll(SearchMetrics metrics) {

        if (metrics != null) {

            metrics.priorityQueuePolls++;
        }
    }

    private static void relaxTry(SearchMetrics metrics) {

        if (metrics != null) {

            metrics.relaxAttempts++;
        }
    }

    private static void trackInsert(SearchMetrics metrics) {

        if (metrics != null) {

            metrics.heapInsertions++;
        }
    }

    private static void trackPoll(SearchMetrics metrics) {

        if (metrics != null) {

            metrics.priorityQueuePolls++;
        }
    }

    private static void markElapsed(SearchMetrics metrics, long t0) {

        if (metrics != null) {

            metrics.elapsedNanosAlgorithm = System.nanoTime() - t0;
        }
    }

    private static final class AStarNode implements Comparable<AStarNode> {

        private final String vertex;

        /** Total estimated cost f=g+h */
        private final double f;

        /** Path cost so far */
        private final double g;

        AStarNode(String vertex, double f, double g) {

            this.vertex = vertex;
            this.f = f;
            this.g = g;
        }

        @Override

        public int compareTo(AStarNode o) {

            int cmp = Double.compare(this.f, o.f);

            if (cmp != 0) {

                return cmp;
            }

            cmp = Double.compare(this.g, o.g);

            if (cmp != 0) {

                return cmp;
            }

            return this.vertex.compareTo(o.vertex);
        }
    }
}

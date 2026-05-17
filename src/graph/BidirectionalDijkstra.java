package graph;

import model.Edge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;

/** Bidirectional Dijkstra for undirected/non-negative graphs with frontier pruning. */
public final class BidirectionalDijkstra {

    private BidirectionalDijkstra() {
    }

    public static ShortestPathResult shortestPath(Graph graph,
                                                  String start,
                                                  String end,
                                                  SearchMetrics metrics) {

        Objects.requireNonNull(graph, "graph");

        long t0 = System.nanoTime();

        if (!graph.hasVertex(start) || !graph.hasVertex(end)) {
            elapsed(metrics, t0);

            return ShortestPathResult.unreachable(start, end);
        }

        if (start.equals(end)) {

            elapsed(metrics, t0);
            bumpInsert(metrics);
            bumpPoll(metrics);

            return ShortestPathResult.of(0.0, Collections.singletonList(start));
        }

        Map<String, Double> df = infinity(graph);

        Map<String, Double> dr = infinity(graph);

        Map<String, String> towardStartParent = new HashMap<>();

        Map<String, String> towardGoalHop = new HashMap<>();

        PriorityQueue<PqNode> pqFwd = new PriorityQueue<>();

        PriorityQueue<PqNode> pqRev = new PriorityQueue<>();

        df.put(start, 0.0);

        dr.put(end, 0.0);

        pqFwd.add(new PqNode(start, 0.0));

        pqRev.add(new PqNode(end, 0.0));

        bumpInsert(metrics);

        bumpInsert(metrics);

        double best = Double.POSITIVE_INFINITY;

        String meeting = null;

        while (!pqFwd.isEmpty() || !pqRev.isEmpty()) {

            double peekF =
                    pqFwd.isEmpty()
                            ? Double.POSITIVE_INFINITY
                            : pqFwd.peek().distance;

            double peekR =
                    pqRev.isEmpty()
                            ? Double.POSITIVE_INFINITY
                            : pqRev.peek().distance;

            if (best < Double.POSITIVE_INFINITY && (!pqFwd.isEmpty()) && (!pqRev.isEmpty())) {

                if (peekF + peekR >= best) {

                    break;
                }
            }

            boolean forward =
                    pqRev.isEmpty() || ((!pqFwd.isEmpty()) && peekF <= peekR);

            if (forward) {

                if (pqFwd.isEmpty()) {

                    continue;
                }

                PqNode popped = pqFwd.poll();

                bumpPoll(metrics);

                String u = popped.vertex;

                double du = df.get(u);

                if (Double.compare(du, popped.distance) != 0) {

                    continue;
                }

                double cross = du + dr.getOrDefault(u, Double.POSITIVE_INFINITY);

                if (cross < best) {

                    best = cross;

                    meeting = u;

                }

                for (Edge e : graph.neighbours(u)) {

                    bumpRelax(metrics);

                    String v = e.getTo();

                    double cand = du + e.getWeight();

                    if (!(cand < df.getOrDefault(v, Double.POSITIVE_INFINITY))) {

                        continue;
                    }

                    df.put(v, cand);

                    towardStartParent.put(v, u);

                    pqFwd.add(new PqNode(v, cand));

                    bumpInsert(metrics);

                    double candCross = cand + dr.getOrDefault(v, Double.POSITIVE_INFINITY);

                    if (candCross < best) {

                        best = candCross;

                        meeting = v;

                    }

                }

            } else {

                if (pqRev.isEmpty()) {

                    continue;
                }

                PqNode popped = pqRev.poll();

                bumpPoll(metrics);

                String u = popped.vertex;

                double du = dr.get(u);

                if (Double.compare(du, popped.distance) != 0) {

                    continue;
                }

                double cross = df.getOrDefault(u, Double.POSITIVE_INFINITY) + du;

                if (cross < best) {

                    best = cross;

                    meeting = u;

                }

                for (Edge e : graph.neighbours(u)) {

                    bumpRelax(metrics);

                    String v = e.getTo();

                    double cand = du + e.getWeight();

                    if (!(cand < dr.getOrDefault(v, Double.POSITIVE_INFINITY))) {

                        continue;
                    }

                    dr.put(v, cand);

                    towardGoalHop.put(v, u);

                    pqRev.add(new PqNode(v, cand));

                    bumpInsert(metrics);

                    double candCross = df.getOrDefault(v, Double.POSITIVE_INFINITY) + cand;

                    if (candCross < best) {

                        best = candCross;

                        meeting = v;

                    }

                }

            }

        }

        elapsed(metrics, t0);

        if (!Double.isFinite(best)) {

            return ShortestPathResult.unreachable(start, end);
        }

        List<String> stitched = reconstruct(start, end, meeting,

                towardStartParent,
                towardGoalHop);

        if (stitched.isEmpty()) {

            return ShortestPathResult.unreachable(start, end);

        }

        return ShortestPathResult.of(costAlongPath(graph, stitched), stitched);
    }

    private static Map<String, Double> infinity(Graph graph) {

        Map<String, Double> map = new HashMap<>();

        for (String v : graph.vertices()) {

            map.put(v, Double.POSITIVE_INFINITY);
        }

        return map;

    }

    private static List<String> reconstruct(String start,

                                            String end,
                                            String meet,

                                            Map<String, String> towardStartParent,

                                            Map<String, String> towardGoalHop) {

        if (meet == null) {

            return Collections.emptyList();
        }

        List<String> head = new ArrayList<>();

        String x = meet;

        while (x != null) {

            head.add(x);

            if (x.equals(start)) {

                break;
            }

            x = towardStartParent.get(x);

        }

        if (head.isEmpty() || !head.get(head.size() - 1).equals(start)) {

            return Collections.emptyList();

        }

        Collections.reverse(head);

        List<String> out = new ArrayList<>(head);

        String follower = towardGoalHop.get(meet);

        while (follower != null) {

            out.add(follower);

            if (follower.equals(end)) {

                break;
            }

            follower = towardGoalHop.get(follower);

        }

        if (!out.get(out.size() - 1).equals(end)) {

            return Collections.emptyList();

        }

        return out;

    }

    private static double costAlongPath(Graph graph, List<String> nodes) {

        double sum = 0.0;

        for (int i = 0; i + 1 < nodes.size(); i++) {

            String cur = nodes.get(i);

            String nxt = nodes.get(i + 1);

            double w = lookupWeight(graph, cur, nxt);

            sum += w;

        }

        return sum;

    }

    private static double lookupWeight(Graph graph, String a, String b) {

        for (Edge edge : graph.neighbours(a)) {

            if (edge.getTo().equals(b)) {

                return edge.getWeight();

            }

        }

        throw new IllegalArgumentException("Edge missing on stitched path.");

    }

    private static void bumpRelax(SearchMetrics metrics) {

        if (metrics != null) {

            metrics.relaxAttempts++;

        }

    }

    private static void bumpInsert(SearchMetrics metrics) {

        if (metrics != null) {

            metrics.heapInsertions++;

        }

    }

    private static void bumpPoll(SearchMetrics metrics) {

        if (metrics != null) {

            metrics.priorityQueuePolls++;

        }

    }

    private static void elapsed(SearchMetrics metrics, long t0) {

        if (metrics != null) {

            metrics.elapsedNanosAlgorithm = System.nanoTime() - t0;

        }

    }

    private static final class PqNode implements Comparable<PqNode> {

        private final String vertex;

        private final double distance;

        private PqNode(String vertex, double distance) {

            this.vertex = vertex;

            this.distance = distance;

        }

        @Override

        public int compareTo(PqNode o) {

            int cmp = Double.compare(distance, o.distance);

            if (cmp != 0) {

                return cmp;
            }

            return vertex.compareTo(o.vertex);

        }

    }

}

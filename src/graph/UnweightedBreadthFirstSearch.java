package graph;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;

/**
 * BFS shortest path counted by hops (uniform edge weights = 1) on existing topology.
 * Used only for analysing the “unweighted graph” scenario in coursework discussion.
 */
public final class UnweightedBreadthFirstSearch {

    private UnweightedBreadthFirstSearch() {
    }

    /** Returns hop count along path ({@link ShortestPathResult#getTotalCost()}) ignoring CSV weights. */
    public static ShortestPathResult shortestPathByHopCount(Graph graph,

                                                            String start,
                                                            String end,
                                                            SearchMetrics metrics) {

        Objects.requireNonNull(graph, "graph");

        long t0 = System.nanoTime();

        if (!graph.hasVertex(start) || !graph.hasVertex(end)) {

            mark(metrics, t0);

            return ShortestPathResult.unreachable(start, end);
        }

        if (start.equals(end)) {

            mark(metrics, t0);
            dequeue(metrics);

            return ShortestPathResult.of(0.0, Collections.singletonList(start));
        }

        Map<String, Integer> depth = new HashMap<>();

        Map<String, String> prev = new HashMap<>();

        Queue<String> q = new ArrayDeque<>();

        depth.put(start, 0);

        q.add(start);

        enqueue(metrics);

        while (!q.isEmpty()) {

            String u = q.poll();

            dequeue(metrics);

            int du = depth.get(u);

            for (model.Edge e : graph.neighbours(u)) {

                bumpRelax(metrics);

                String v = e.getTo();

                if (depth.containsKey(v)) {

                    continue;
                }

                depth.put(v, du + 1);

                prev.put(v, u);

                if (v.equals(end)) {

                    q.clear();

                    break;
                }

                q.add(v);

                enqueue(metrics);
            }

        }

        mark(metrics, t0);

        if (!depth.containsKey(end)) {

            return ShortestPathResult.unreachable(start, end);

        }

        List<String> path = new ArrayList<>();

        String cursor = end;

        while (cursor != null) {

            path.add(cursor);

            if (cursor.equals(start)) {

                break;
            }

            cursor = prev.get(cursor);

        }

        if (!path.get(path.size() - 1).equals(start)) {

            return ShortestPathResult.unreachable(start, end);
        }

        Collections.reverse(path);

        return ShortestPathResult.of(depth.get(end), path);
    }

    private static void bumpRelax(SearchMetrics metrics) {

        if (metrics != null) {

            metrics.relaxAttempts++;

        }

    }

    private static void dequeue(SearchMetrics metrics) {

        if (metrics != null) {

            metrics.priorityQueuePolls++;

        }

    }

    private static void enqueue(SearchMetrics metrics) {

        if (metrics != null) {

            metrics.heapInsertions++;

        }

    }

    private static void mark(SearchMetrics metrics, long t0) {

        if (metrics != null) {

            metrics.elapsedNanosAlgorithm = System.nanoTime() - t0;

        }

    }

}

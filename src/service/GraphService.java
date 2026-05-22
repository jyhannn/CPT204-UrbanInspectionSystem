package service;

import graph.BidirectionalDijkstra;
import graph.Dijkstra;
import graph.Graph;
import graph.SearchMetrics;
import graph.ShortestPathResult;
import graph.UnweightedBreadthFirstSearch;
import model.Location;
import sort.QuickSortMiddlePivot;
import sort.Sorter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class GraphService {

    /** Prints Task B cases 1–4 (Dijkstra core). */
    public static void runTaskB(Graph graph,
                                List<Location> datasetA,
                                List<Location> datasetB,
                                List<Location> datasetC) {

        runTaskB(graph, datasetA, datasetB, datasetC, false);
    }

    /** Same as {@link #runTaskB(Graph, List, List, List)}; with {@code benchmark}, prints Case 2 timing compare ({@code Main --bench}). */
    public static void runTaskB(Graph graph,
                                List<Location> datasetA,
                                List<Location> datasetB,
                                List<Location> datasetC,
                                boolean benchmark) {

        runTaskBBody(graph, datasetA, datasetB, datasetC, benchmark);
    }

    /** Prints one route in the same style as the Task&nbsp;B case blocks (used for console route lookup). */
    public static void printPathQueryResult(Graph graph,
                                            String title,
                                            ShortestPathResult outcome) {

        printCase(graph, title, outcome);

    }

    private static void runTaskBBody(Graph graph,
                                     List<Location> datasetA,
                                     List<Location> datasetB,
                                     List<Location> datasetC,
                                     boolean benchmark) {

        List<Location> topA = top10(sortedCopy(datasetA));

        List<Location> topB = top10(sortedCopy(datasetB));

        List<Location> topC = top10(sortedCopy(datasetC));

        String a1 = idAt(topA, 0);
        String a10 = idAt(topA, 9);
        String b1 = idAt(topB, 0);
        String b5 = idAt(topB, 4);
        String c1 = idAt(topC, 0);
        String c5 = idAt(topC, 4);

        System.out.println(
                "\n==================== Task B: Shortest Paths (Dijkstra core) ====================");

        System.out.println("Selected nodes (indices 1-based within top-10):");
        System.out.println("  A1 = " + a1 + ", A10 = " + a10);
        System.out.println("  B1 = " + b1 + ", B5 = " + b5);
        System.out.println("  C1 = " + c1 + ", C5 = " + c5);
        System.out.println();

        ShortestPathResult caseOne = queryCase1(graph, a1);
        ShortestPathResult caseTwo = Dijkstra.shortestPath(graph, a1, a10);
        ShortestPathResult caseThree = queryViaWaypoint(graph, a1, b5, b1);
        ShortestPathResult caseFour = queryTwoWaypoints(graph, a1, b5, c5, c1);

        printCase(graph, "Case 1 — A1 to itself", caseOne);
        printCase(graph, "Case 2 — A1 to A10", caseTwo);
        printCase(graph, "Case 3 — A1 to B1 via B5", caseThree);
        printCase(graph, "Case 4 — A1 to C1 via B5 then C5", caseFour);

        if (benchmark) {
            printAlgorithmBenchmark(graph, caseTwo, a1, a10);
        }

        System.out.println(
                "==============================================================================\n");
    }

    /**
     * Same topology as {@code paths.csv}, but every edge is set to {@code 1.0} in memory — no CSV edit.
     * Compares hop-minimising BFS (ignoring real CSV weights) with Dijkstra on that unit-weight graph for Case&nbsp;2
     * (A1→A10). For coursework discussion: under uniform weights, min hops ≡ min summed weight.
     *
     * <p>CLI: {@code java … Main --unit-weight-compare}
     */
    public static void printCase2UnitWeightVersusHopBfs(Graph graph, List<Location> datasetA) {

        List<Location> topA = top10(sortedCopy(datasetA));

        String a1 = idAt(topA, 0);

        String a10 = idAt(topA, 9);

        System.out.println("\n--- BFS hops vs Dijkstra on w=1 graph ---");

        System.out.println("Graph: in-memory copy, every edge weight 1. Same edges as paths.csv.");

        System.out.println("Endpoints: " + a1 + " → " + a10 + " (Task B Case 2).");

        System.out.println();

        Graph unitWeights = Graph.copyWithUniformEdgeWeight(graph, 1.0);

        ShortestPathResult hopResult =
                UnweightedBreadthFirstSearch.shortestPathByHopCount(unitWeights, a1, a10, null);

        ShortestPathResult unitDijkstra = Dijkstra.shortestPath(unitWeights, a1, a10);

        System.out.println("(A) BFS: pick the route that crosses the smallest number of edges (fewest hops).");

        if (!hopResult.isReachable()) {

            System.out.println("  no path");

        } else {

            List<String> hopNodes = hopResult.getNodes();

            int hopEdges = hopNodes.size() - 1;

            System.out.println("  path: " + String.join(" -> ", hopNodes));

            System.out.printf("  how many hops: %d  (printed cost field: %.6f)%n", hopEdges, hopResult.getTotalCost());

        }

        System.out.println();

        System.out.println("(B) Dijkstra on the copy where every edge costs 1:");
        System.out.println("    lowest sum of edge costs here is the same thing as \"fewest hops\".");

        if (!unitDijkstra.isReachable()) {

            System.out.println("  no path");

        } else {

            List<String> dijNodes = unitDijkstra.getNodes();

            int dijEdges = dijNodes.size() - 1;

            System.out.println("  path: " + String.join(" -> ", dijNodes));

            System.out.printf("  total %.6f  (%d edges)%n",

                    unitDijkstra.getTotalCost(), dijEdges);

        }

        System.out.println();

        if (hopResult.isReachable() && unitDijkstra.isReachable()) {

            printUnitWeightRoughStats(unitWeights, a1, a10);

        }

        System.out.println();

    }

    /** Mean timings and counters on the {@code w=1} copy; plain sentences (no monospace table). */
    private static void printUnitWeightRoughStats(Graph unitGraph,

                                                 String start,

                                                  String goal) {

        final int warmup = 12;

        final int samples = 40;

        for (int i = 0; i < warmup; i++) {

            UnweightedBreadthFirstSearch.shortestPathByHopCount(unitGraph, start, goal, null);

            Dijkstra.shortestPath(unitGraph, start, goal, null);

        }

        long sumNanosBfs = 0;

        long sumNanosDij = 0;

        long sumBfsPush = 0;

        long sumBfsPop = 0;

        long sumBfsRelax = 0;

        long sumDijPush = 0;

        long sumDijPop = 0;

        long sumDijRelax = 0;

        for (int i = 0; i < samples; i++) {

            SearchMetrics mb = new SearchMetrics();

            UnweightedBreadthFirstSearch.shortestPathByHopCount(unitGraph, start, goal, mb);

            sumNanosBfs += mb.elapsedNanosAlgorithm;

            sumBfsPush += mb.heapInsertions;

            sumBfsPop += mb.priorityQueuePolls;

            sumBfsRelax += mb.relaxAttempts;

            SearchMetrics md = new SearchMetrics();

            Dijkstra.shortestPath(unitGraph, start, goal, md);

            sumNanosDij += md.elapsedNanosAlgorithm;

            sumDijPush += md.heapInsertions;

            sumDijPop += md.priorityQueuePolls;

            sumDijRelax += md.relaxAttempts;

        }

        double n = samples;

        double avgUsBfs = sumNanosBfs / n / 1_000.0;

        double avgUsDij = sumNanosDij / n / 1_000.0;

        double eBfs = sumBfsPush / n;

        double eDij = sumDijPush / n;

        double dBfs = sumBfsPop / n;

        double dDij = sumDijPop / n;

        double rBfs = sumBfsRelax / n;

        double rDij = sumDijRelax / n;

        System.out.println("(C) " + warmup + " warmup, " + samples + " timed runs.");

        double timeRatio = avgUsDij > 1e-9 ? avgUsBfs / avgUsDij : 0.0;

        System.out.printf(
                "Mean time %.2f us vs %.2f us (ratio BFS/Dijk %.3f).%n",

                avgUsBfs,

                avgUsDij,

                timeRatio);

        System.out.printf(
                "Workload per run (enqueue / dequeue / relax): "
                        + "BFS %.0f / %.0f / %.0f; Dijkstra %.0f / %.0f / %.0f.%n",

                eBfs,

                dBfs,

                rBfs,

                eDij,

                dDij,

                rDij);

        System.out.println("(enqueue - heapInsertions, dequeue - priorityQueuePolls, relax - relaxAttempts.)");

    }

    /**
     * Weighted shortest concatenation {@code start → w₁ → … → wₖ → goal} where each consecutive pair is
     * optimized by Dijkstra. Empty intermediate list ⇒ ordinary {@code start → goal}.
     *
     * <p>Unrecognised identifiers (missing from {@code paths.csv}) yield an unreachable result.
     */
    public static ShortestPathResult shortestPathViaWaypoints(Graph graph,

                                                              String start,
                                                              String goal,

                                                              List<String> waypointIds) {

        Objects.requireNonNull(graph);

        Objects.requireNonNull(start);

        Objects.requireNonNull(goal);

        List<String> cleaned = normalizeWaypoints(waypointIds == null ? List.of() : waypointIds);

        String origin = start.trim();

        String target = goal.trim();

        List<String> chain = new ArrayList<>(cleaned.size() + 2);

        chain.add(origin);

        chain.addAll(cleaned);

        chain.add(target);

        String safeStartLabel = origin.isEmpty() ? start : origin;

        String safeGoalLabel = target.isEmpty() ? goal : target;

        for (String marker : chain) {

            if (marker.isEmpty() || !graph.hasVertex(marker)) {

                return ShortestPathResult.unreachable(safeStartLabel, safeGoalLabel);
            }

        }

        ShortestPathResult accumulator = null;

        for (int i = 0; i + 1 < chain.size(); i++) {

            ShortestPathResult leg =
                    Dijkstra.shortestPath(graph, chain.get(i), chain.get(i + 1));

            accumulator = accumulator == null ? leg : concatenate(accumulator, leg);

            if (!accumulator.isReachable()) {

                return accumulator;

            }

        }

        return Objects.requireNonNull(accumulator);

    }

    private static List<String> normalizeWaypoints(List<String> tokens) {

        List<String> out = new ArrayList<>();

        if (tokens == null) {

            return out;

        }

        for (String raw : tokens) {

            if (raw == null) {

                continue;

            }

            String piece = raw.trim();

            if (piece.isEmpty()) {

                continue;

            }

            out.add(piece);

        }

        return out;

    }

    /** Case 2 only — Dijkstra vs bidirectional Dijkstra ({@code Main --bench}). */
    private static void printAlgorithmBenchmark(Graph graph,
                                                ShortestPathResult weightedTruth,
                                                String start,
                                                String goal) {

        System.out.println("--- Extended benchmark (Case 2 weighted routing) ---");

        if (!weightedTruth.isReachable()) {
            System.out.println("  Skipped — target unreachable.");
            System.out.println();
            return;
        }

        final int warmup = 12;
        final int samples = 40;

        summarizeRuns("Dijkstra (baseline)", warmup, samples,
                metrics -> Dijkstra.shortestPath(graph, start, goal, metrics));

        summarizeRuns("Bidirectional Dijkstra", warmup, samples,
                metrics -> BidirectionalDijkstra.shortestPath(graph, start, goal, metrics));

        System.out.printf(
                "  Weighted shortest distance reference = %.6f%n%n",
                weightedTruth.getTotalCost());
    }

    @FunctionalInterface
    private interface MetricsJob {

        void run(SearchMetrics metrics);

    }

    private static void summarizeRuns(String label,
                                      int warmup,
                                      int samples,
                                      MetricsJob job) {

        for (int i = 0; i < warmup; i++) {
            SearchMetrics discard = new SearchMetrics();
            job.run(discard);
        }

        long sumNanos = 0;
        long inserts = 0;
        long polls = 0;
        long relax = 0;

        for (int i = 0; i < samples; i++) {
            SearchMetrics metrics = new SearchMetrics();
            job.run(metrics);
            sumNanos += metrics.elapsedNanosAlgorithm;
            inserts += metrics.heapInsertions;
            polls += metrics.priorityQueuePolls;
            relax += metrics.relaxAttempts;
        }

        double denom = samples;

        System.out.printf(
                "  %-30s avg %9.3f μs | heap push %6.1f poll %8.2f relax %8.1f%n",
                label,
                sumNanos / denom / 1_000.0,
                inserts / denom,
                polls / denom,
                relax / denom);
    }

    private static ShortestPathResult queryCase1(Graph graph, String node) {
        return Dijkstra.shortestPath(graph, node, node);

    }

    private static ShortestPathResult queryViaWaypoint(Graph graph,
                                                       String start,
                                                       String waypoint,
                                                       String destination) {

        return shortestPathViaWaypoints(graph, start, destination, List.of(waypoint));

    }

    private static ShortestPathResult queryTwoWaypoints(Graph graph,

                                                        String start,
                                                        String waypoint1,

                                                        String waypoint2,
                                                        String destination) {

        return shortestPathViaWaypoints(graph, start, destination, List.of(waypoint1, waypoint2));

    }

    private static ShortestPathResult concatenate(ShortestPathResult first,

                                                  ShortestPathResult second) {

        if ((!first.isReachable()) || (!second.isReachable())) {

            return ShortestPathResult.unreachable("", "");
        }

        List<String> head = first.getNodes();

        List<String> tail = second.getNodes();

        if ((head.isEmpty()) || tail.isEmpty()) {

            return ShortestPathResult.unreachable("", "");

        }

        if (!head.get(head.size() - 1).equals(tail.get(0))) {

            return ShortestPathResult.unreachable("", "");

        }

        List<String> merged = new ArrayList<>(head.subList(0, head.size() - 1));

        merged.addAll(tail);

        return ShortestPathResult.of(first.getTotalCost() + second.getTotalCost(), merged);

    }

    private static void printCase(Graph graph,
                                  String title,
                                  ShortestPathResult outcome) {

        System.out.println("--- " + title + " ---");

        boolean fine = graph != null && outcome.isReachable();

        if (!fine) {

            System.out.println("  No path found.");

            System.out.println();

            return;
        }

        List<String> path = outcome.getNodes();

        System.out.println("  Start:       " + path.get(0));

        System.out.println("  Destination: " + path.get(path.size() - 1));

        System.out.println("  Path:        " + String.join(" -> ", path));

        System.out.printf("  Total cost: %.6f%n", outcome.getTotalCost());

        System.out.println();
    }

    private static List<Location> sortedCopy(List<Location> dataset) {

        List<Location> copy = new ArrayList<>(dataset);

        Sorter sorter = new QuickSortMiddlePivot();

        sorter.sort(copy);

        return copy;
    }

    private static List<Location> top10(List<Location> sortedDescending) {

        List<Location> slice = new ArrayList<>();

        int limit = Math.min(10, sortedDescending.size());

        for (int i = 0; i < limit; i++) {

            slice.add(sortedDescending.get(i));
        }

        return slice;

    }

    private static String idAt(List<Location> list, int idx) {

        if (idx < 0 || idx >= list.size()) {

            throw new IllegalArgumentException("Top-10 list missing slot " + (idx + 1));

        }

        return list.get(idx).getLocationId();

    }

}

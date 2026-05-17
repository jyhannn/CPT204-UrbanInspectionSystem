package service;

import graph.AStar;
import graph.BidirectionalDijkstra;
import graph.Dijkstra;
import graph.Graph;
import graph.SearchMetrics;
import graph.ShortestPathResult;
import graph.UnweightedBreadthFirstSearch;
import graph.layout.PlanarPoint;
import graph.layout.SyntheticLayout;
import graph.layout.WeightedForceDirectedLayout;
import model.Location;
import sort.QuickSortMiddlePivot;
import sort.Sorter;
import ui.GraphOutcomeLauncher;
import ui.GraphOutcomePanel;

import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

public class GraphService {

    /** Back-compat: sorting + shortest paths without extra demos. */
    public static void runTaskB(Graph graph,
                                List<Location> datasetA,
                                List<Location> datasetB,
                                List<Location> datasetC) {

        runTaskB(graph, datasetA, datasetB, datasetC, false, false);
    }

    /**
     * Task B with optional Swing preview and benchmarking.
     *
     * @param openVisualization {@code Main --visual} — subgraph seeded from {@link SyntheticLayout} then refined
     *                          by {@link WeightedForceDirectedLayout} (edge-length targets ∝ CSV weights).
     * @param benchmark         {@code --bench}
     */
    public static void runTaskB(Graph graph,
                                List<Location> datasetA,
                                List<Location> datasetB,
                                List<Location> datasetC,
                                boolean openVisualization,
                                boolean benchmark) {

        List<Location> topA = top10(sortedCopy(datasetA));

        List<Location> topB = top10(sortedCopy(datasetB));

        List<Location> topC = top10(sortedCopy(datasetC));

        System.out.println(
                "\n==================== Task B: Shortest Paths (Dijkstra core) ====================");

        String a1 = idAt(topA, 0);
        String a10 = idAt(topA, 9);
        String b1 = idAt(topB, 0);
        String b5 = idAt(topB, 4);
        String c1 = idAt(topC, 0);
        String c5 = idAt(topC, 4);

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

        Map<String, PlanarPoint> planar = SyntheticLayout.fromLocationIds(graph);

        if (benchmark) {
            printAlgorithmBenchmark(graph, planar, caseTwo, a1, a10);
        }

        if (openVisualization) {

            openVisualizationWindow(graph,

                    planar,
                    a1,
                    a10,
                    b1,
                    b5,
                    c1,
                    c5,
                    caseTwo,
                    caseThree,
                    caseFour);
        }

        System.out.println(
                "==============================================================================\n");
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

    /**
     * Schematic subgraph preview ({@link WeightedForceDirectedLayout}) — same pipeline as Task B.
     *
     * <p>No‑op under a headless JVM or when {@code result} is unreachable.
     */
    public static void openQueryRouteVisualization(Graph graph, ShortestPathResult result) {

        if ((result == null) || (!result.isReachable())) {

            return;

        }

        if (GraphicsEnvironment.isHeadless()) {

            System.out.println(
                    "(Route preview skipped — headless JVM. Run locally with GUI to enable Swing window.)");

            return;

        }

        showPreparedRoutePreview(prepareQueryRoutePreview(graph, result));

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

    private static void revealGraphVisualization(Graph fullGraph,

                                                 Map<String, PlanarPoint> planar,

                                                 List<String> pinnedSeedVertices,

                                                 List<List<String>> overlays,

                                                 List<String> legends,

                                                 Map<String, String> captions,

                                                 String frameTitle,

                                                 String bannerHtmlOrNull) {

        if (GraphicsEnvironment.isHeadless()) {

            System.out.println(
                    "(Visualization skipped — headless JVM. Run locally with GUI to enable Swing window.)");

            return;

        }

        if (overlays.isEmpty()) {

            System.out.println("(Visualization skipped — no reachable overlays.)");

            return;

        }

        NeighbourhoodLayoutArtifacts physical =
                computeNeighbourhoodLayout(fullGraph,

                        planar,

                        pinnedSeedVertices,

                        overlays);

        GraphOutcomePanel panel =
                new GraphOutcomePanel(physical.preview(),

                        physical.layoutProjected(),
                        overlays,
                        captions,

                        legends);

        GraphOutcomeLauncher.show(panel,

                frameTitle,
                bannerHtmlOrNull);

    }

    /** Heavy graph layout pass — callable off the EDT. */
    private record NeighbourhoodLayoutArtifacts(Graph preview, Map<String, PlanarPoint> layoutProjected) {}

    private static NeighbourhoodLayoutArtifacts computeNeighbourhoodLayout(Graph fullGraph,

                                                                           Map<String, PlanarPoint> planar,

                                                                           List<String> pinnedSeedVertices,

                                                                           List<List<String>> overlays) {

        List<String> seeds = new ArrayList<>(pinnedSeedVertices);

        for (List<String> path : overlays) {

            seeds.addAll(path);

        }

        Graph preview =
                GraphOutcomePanel.extractNeighbourhood(fullGraph, seeds, 1, 480);

        Map<String, PlanarPoint> lattice =
                GraphOutcomePanel.filterLayout(preview, planar);

        System.out.println("  Computing weighted force-directed layout… (may take ~3–18s)");

        Map<String, PlanarPoint> refined =
                WeightedForceDirectedLayout.arrange(preview, lattice, 280);

        return new NeighbourhoodLayoutArtifacts(preview, refined);

    }

    /**
     * Packaged subgraph + layout for schematic preview (no Swing yet) — invoke from {@link javax.swing.SwingWorker}.
     *
     * @return {@code null} when {@code outcome} is missing or unreachable
     */
    public static PreparedRoutePreview prepareQueryRoutePreview(Graph graph, ShortestPathResult outcome) {

        if ((outcome == null) || (!outcome.isReachable())) {

            return null;

        }

        Map<String, PlanarPoint> planar = SyntheticLayout.fromLocationIds(graph);

        ArrayList<List<String>> overlays = new ArrayList<>();

        overlays.add(new ArrayList<>(outcome.getNodes()));

        NeighbourhoodLayoutArtifacts physical =
                computeNeighbourhoodLayout(graph,

                        planar,
                        new ArrayList<>(outcome.getNodes()),
                        overlays);

        List<String> legends =
                List.of("Query route (weighted, shortest under fixed waypoint order)");

        Map<String, String> emptyCaptions = Map.of();

        return new PreparedRoutePreview(physical.preview(),

                physical.layoutProjected(),
                overlays,
                legends,

                emptyCaptions,

                "Custom route — schematic preview",
                GraphOutcomeLauncher.QUERY_ROUTE_BANNER_HTML);

    }

    public record PreparedRoutePreview(Graph subgraph,

                                       Map<String, PlanarPoint> layoutProjected,
                                       List<List<String>> overlays,
                                       List<String> legends,

                                       Map<String, String> roleCaptions,
                                       String frameTitle,
                                       String bannerHtmlOrNull) {}

    /** Must run on the Swing EDT. */
    public static void showPreparedRoutePreview(PreparedRoutePreview preview) {

        if (preview == null) {

            return;

        }

        GraphOutcomePanel panel =
                new GraphOutcomePanel(preview.subgraph(),

                        preview.layoutProjected(),
                        preview.overlays(),

                        preview.roleCaptions(),

                        preview.legends());

        GraphOutcomeLauncher.show(panel,

                preview.frameTitle(),

                preview.bannerHtmlOrNull());

    }

    /** Case 2 only — produces numbers for §2.5 tables. */
    private static void printAlgorithmBenchmark(Graph graph,
                                                Map<String, PlanarPoint> coords,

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

        summarizeRuns("A* + scaled Euclidean h", warmup, samples,
                metrics -> AStar.shortestPath(graph, start, goal, coords, metrics));

        SearchMetrics hopMetrics = new SearchMetrics();

        ShortestPathResult hopPath =
                UnweightedBreadthFirstSearch.shortestPathByHopCount(graph, start, goal, hopMetrics);

        System.out.printf(
                "  BFS-hop path length (CSV weights ignored) = %.4f%n",
                hopPath.isReachable() ? hopPath.getTotalCost() : Double.NaN);

        System.out.printf(
                "  Weighted shortest distance reference = %.6f%n%n",

                weightedTruth.getTotalCost());
    }

    private static void summarizeRuns(String label,

                                      int warmup,
                                      int samples,

                                      Consumer<SearchMetrics> job) {

        for (int i = 0; i < warmup; i++) {

            SearchMetrics discard = new SearchMetrics();

            job.accept(discard);

        }

        long sumNanos = 0;

        long inserts = 0;

        long polls = 0;

        long relax = 0;

        for (int i = 0; i < samples; i++) {

            SearchMetrics metrics = new SearchMetrics();

            job.accept(metrics);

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

    private static void openVisualizationWindow(Graph fullGraph,

                                                Map<String, PlanarPoint> planar,

                                                String a1,
                                                String a10,

                                                String b1,
                                                String b5,

                                                String c1,
                                                String c5,

                                                ShortestPathResult caseTwo,
                                                ShortestPathResult caseThree,
                                                ShortestPathResult caseFour) {

        List<List<String>> layers = new ArrayList<>();

        List<String> legends = new ArrayList<>();

        if (caseTwo.isReachable()) {
            layers.add(new ArrayList<>(caseTwo.getNodes()));
            legends.add("Case 2 — A1 to A10 (weighted)");
        }

        if (caseThree.isReachable()) {

            layers.add(new ArrayList<>(caseThree.getNodes()));

            legends.add("Case 3 — A1 to B1 via B5");

        }

        if (caseFour.isReachable()) {

            layers.add(new ArrayList<>(caseFour.getNodes()));

            legends.add("Case 4 — A1 to C1 via B5 then C5");

        }

        if (layers.isEmpty()) {

            System.out.println("(Visualization skipped — no reachable overlays.)");

            return;

        }

        System.out.println(
                "  Note: the graph image is schematic only — paths.csv has no coordinates; "
                        + "node positions separate routes visually. Optimality uses summed edge weights "
                        + "(see Total cost for each Case in the console).");

        System.out.println(
                "  Layout: SyntheticLayout planar seed (ID-derived grid on the subgraph) "
                        + "→ weighted springs + pairwise repulsion (target edge lengths ∝ CSV weights).");

        Map<String, String> captions = new LinkedHashMap<>();

        captions.put(a1, "A1");

        captions.put(a10, "A10");

        captions.put(b1, "B1");

        captions.put(b5, "B5");

        captions.put(c1, "C1");

        captions.put(c5, "C5");

        List<String> anchors = List.of(a1, a10, b1, b5, c1, c5);

        revealGraphVisualization(fullGraph,

                planar,
                new ArrayList<>(anchors),
                layers,
                legends,

                captions,

                "Task B — SyntheticLayout + weighted springs",

                null);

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

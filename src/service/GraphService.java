package service;

import graph.Dijkstra;
import graph.Graph;
import graph.ShortestPathResult;
import model.Location;
import sort.QuickSortMiddlePivot;
import sort.Sorter;

import java.util.ArrayList;
import java.util.List;

public class GraphService {

    /**
     * Task B: shortest-path queries; top-10 order matches SortingService
     * (QuickSort middle pivot — same ranking rule as printed in Task A runs).
     */
    public static void runTaskB(Graph graph,
                               List<Location> datasetA,
                               List<Location> datasetB,
                               List<Location> datasetC) {

        List<Location> topA = top10(sortedCopy(datasetA));
        List<Location> topB = top10(sortedCopy(datasetB));
        List<Location> topC = top10(sortedCopy(datasetC));

        System.out.println("\n==================== Task B: Shortest Paths (Dijkstra) ====================");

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

        printCase(graph, "Case 1 — A1 to itself",
                queryCase1(graph, a1));

        printCase(graph, "Case 2 — A1 to A10",
                Dijkstra.shortestPath(graph, a1, a10));

        printCase(graph, "Case 3 — A1 to B1 via B5",
                queryViaWaypoint(graph, a1, b5, b1));

        printCase(graph, "Case 4 — A1 to C1 via B5 then C5",
                queryTwoWaypoints(graph, a1, b5, c5, c1));

        System.out.println("=============================================================================\n");
    }

    private static ShortestPathResult queryCase1(Graph graph, String node) {
        return Dijkstra.shortestPath(graph, node, node);
    }

    /**
     * Shortest route that visits middle then end in order (two Dijkstra legs).
     */
    private static ShortestPathResult queryViaWaypoint(Graph graph,
                                                       String start,
                                                       String waypoint,
                                                       String destination) {

        ShortestPathResult leg1 =
                Dijkstra.shortestPath(graph, start, waypoint);

        ShortestPathResult leg2 =
                Dijkstra.shortestPath(graph, waypoint, destination);

        return concatenate(leg1, leg2);
    }

    /**
     * Waypoints visited in fixed order w1 → w2 before reaching destination.
     */
    private static ShortestPathResult queryTwoWaypoints(Graph graph,
                                                         String start,
                                                         String waypoint1,
                                                         String waypoint2,
                                                         String destination) {

        ShortestPathResult combined =
                queryViaWaypoint(graph, start, waypoint1, waypoint2);

        if (!combined.isReachable()) {
            return combined;
        }

        ShortestPathResult tail =
                Dijkstra.shortestPath(graph, waypoint2, destination);

        return concatenate(combined, tail);
    }

    private static ShortestPathResult concatenate(ShortestPathResult first,
                                                 ShortestPathResult second) {

        if (!first.isReachable() || !second.isReachable()) {
            return ShortestPathResult.unreachable("", "");
        }

        List<String> a = first.getNodes();
        List<String> b = second.getNodes();

        if (a.isEmpty() || b.isEmpty()) {
            return ShortestPathResult.unreachable("", "");
        }

        String joinA = a.get(a.size() - 1);
        String joinB = b.get(0);

        if (!joinA.equals(joinB)) {
            return ShortestPathResult.unreachable("", "");
        }

        List<String> merged = new ArrayList<>(a.subList(0, a.size() - 1));
        merged.addAll(b);

        return ShortestPathResult.of(first.getTotalCost() + second.getTotalCost(),
                merged);
    }

    private static void printCase(Graph graph,
                                  String title,
                                  ShortestPathResult result) {

        System.out.println("--- " + title + " ---");

        // Optional sanity check (nodes referenced by Task A selections)
        boolean ok = graph != null && result.isReachable();
        if (!ok) {
            System.out.println("  No path found.");
            System.out.println();
            return;
        }

        List<String> path = result.getNodes();

        System.out.println("  Start:       " + path.get(0));
        System.out.println("  Destination: " + path.get(path.size() - 1));

        System.out.println("  Path:        "
                + String.join(" -> ", path));

        System.out.printf("  Total cost: %.6f%n", result.getTotalCost());
        System.out.println();
    }

    private static List<Location> sortedCopy(List<Location> dataset) {

        List<Location> copy = new ArrayList<>(dataset);
        Sorter sorter = new QuickSortMiddlePivot();
        sorter.sort(copy);
        return copy;
    }

    private static List<Location> top10(List<Location> sortedDescending) {

        List<Location> top = new ArrayList<>();

        int n = Math.min(10, sortedDescending.size());
        for (int i = 0; i < n; i++) {
            top.add(sortedDescending.get(i));
        }

        return top;
    }

    private static String idAt(List<Location> list, int index) {

        if (index < 0 || index >= list.size()) {
            throw new IllegalArgumentException(
                    "Top-10 list does not contain index " + (index + 1));
        }

        return list.get(index).getLocationId();
    }
}

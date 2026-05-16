package graph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Holds a reconstructed shortest path and its total cost on a weighted graph.
 */
public class ShortestPathResult {

    private final boolean reachable;
    private final double totalCost;
    private final List<String> nodes;

    private ShortestPathResult(boolean reachable, double totalCost, List<String> nodes) {
        this.reachable = reachable;
        this.totalCost = totalCost;
        this.nodes = nodes;
    }

    public static ShortestPathResult unreachable(String start, String end) {
        return new ShortestPathResult(false,
                Double.POSITIVE_INFINITY,
                Collections.emptyList());
    }

    public static ShortestPathResult of(double totalCost, List<String> path) {
        return new ShortestPathResult(true, totalCost, new ArrayList<>(path));
    }

    public boolean isReachable() {
        return reachable;
    }

    public double getTotalCost() {
        return totalCost;
    }

    public List<String> getNodes() {
        return Collections.unmodifiableList(nodes);
    }
}

package graph;

import model.Edge;
import model.WeightedEdge;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;

public class WeightedGraph<V> extends UnweightedGraph<V> {

    public WeightedGraph() {
    }

    public boolean addUndirectedEdge(V from, V to, double weight) {
        addVertex(from);
        addVertex(to);

        int u = getIndex(from);
        int v = getIndex(to);

        WeightedEdge forward = new WeightedEdge(u, v, weight);
        WeightedEdge backward = new WeightedEdge(v, u, weight);

        boolean added = false;
        if (!containsDirectedEdge(u, v)) {
            neighbors.get(u).add(forward);
            added = true;
        }
        if (!containsDirectedEdge(v, u)) {
            neighbors.get(v).add(backward);
            added = true;
        }
        return added;
    }

    public boolean addWeightedEdge(int u, int v, double weight) {
        if (u < 0 || u >= getSize() || v < 0 || v >= getSize()) {
            throw new IllegalArgumentException("Edge index out of range: (" + u + ", " + v + ")");
        }

        WeightedEdge forward = new WeightedEdge(u, v, weight);
        WeightedEdge backward = new WeightedEdge(v, u, weight);
        boolean added = false;

        if (!containsDirectedEdge(u, v)) {
            neighbors.get(u).add(forward);
            added = true;
        }
        if (!containsDirectedEdge(v, u)) {
            neighbors.get(v).add(backward);
            added = true;
        }
        return added;
    }

    private boolean containsDirectedEdge(int u, int v) {
        for (Edge edge : neighbors.get(u)) {
            if (edge.v == v) {
                return true;
            }
        }
        return false;
    }

    public double getWeight(int u, int v) {
        for (Edge edge : neighbors.get(u)) {
            if (edge.v == v) {
                return ((WeightedEdge) edge).weight;
            }
        }
        throw new IllegalArgumentException("Edge does not exist: (" + u + ", " + v + ")");
    }

    public void printWeightedEdges() {
        for (int i = 0; i < getSize(); i++) {
            System.out.print(getVertex(i) + " (" + i + "): ");
            for (Edge edge : neighbors.get(i)) {
                WeightedEdge weighted = (WeightedEdge) edge;
                System.out.print("(" + edge.u + ", " + edge.v + ", " + weighted.weight + ") ");
            }
            System.out.println();
        }
    }

    // single-source Dijkstra
    public ShortestPathTree getShortestPath(int sourceVertex) {
        double[] cost = new double[getSize()];
        Arrays.fill(cost, Double.POSITIVE_INFINITY);
        cost[sourceVertex] = 0.0;

        int[] parent = new int[getSize()];
        Arrays.fill(parent, -1);

        List<Integer> searchOrder = new ArrayList<>();
        PriorityQueue<VertexCost> queue = new PriorityQueue<>();
        queue.offer(new VertexCost(sourceVertex, 0.0));

        while (!queue.isEmpty()) {
            VertexCost current = queue.poll();
            int u = current.vertexIndex;

            if (current.cost > cost[u]) {
                continue;
            }

            searchOrder.add(u);

            for (Edge edge : neighbors.get(u)) {
                int v = edge.v;
                double weight = ((WeightedEdge) edge).weight;
                double candidate = cost[u] + weight;

                if (candidate < cost[v]) {
                    cost[v] = candidate;
                    parent[v] = u;
                    queue.offer(new VertexCost(v, candidate));
                }
            }
        }

        return new ShortestPathTree(sourceVertex, parent, searchOrder, cost);
    }

    public ShortestPathResult shortestPathBetween(V start, V goal) {
        return shortestPathBetween(start, goal, null);
    }

    // shortest path between two nodes (Task B)
    public ShortestPathResult shortestPathBetween(V start,
                                                  V goal,
                                                  SearchMetrics metrics) {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(goal, "goal");

        long t0 = System.nanoTime();

        if (!hasVertex(start) || !hasVertex(goal)) {
            markElapsed(metrics, t0);
            return ShortestPathResult.unreachable(String.valueOf(start), String.valueOf(goal));
        }

        if (start.equals(goal)) {
            markElapsed(metrics, t0);
            recordHeapInsert(metrics);
            recordHeapPoll(metrics);
            return ShortestPathResult.of(0.0, Collections.singletonList(String.valueOf(start)));
        }

        int startIndex = getIndex(start);
        int goalIndex = getIndex(goal);

        double[] cost = new double[getSize()];
        Arrays.fill(cost, Double.POSITIVE_INFINITY);
        cost[startIndex] = 0.0;

        int[] parent = new int[getSize()];
        Arrays.fill(parent, -1);

        PriorityQueue<VertexCost> queue = new PriorityQueue<>();
        queue.offer(new VertexCost(startIndex, 0.0));
        recordHeapInsert(metrics);

        while (!queue.isEmpty()) {
            VertexCost current = queue.poll();
            recordHeapPoll(metrics);

            int u = current.vertexIndex;
            if (current.cost > cost[u]) {
                continue;
            }

            if (u == goalIndex) {
                break;
            }

            for (Edge edge : neighbors.get(u)) {
                recordRelax(metrics);

                int v = edge.v;
                double candidate = cost[u] + ((WeightedEdge) edge).weight;

                if (candidate < cost[v]) {
                    cost[v] = candidate;
                    parent[v] = u;
                    queue.offer(new VertexCost(v, candidate));
                    recordHeapInsert(metrics);
                }
            }
        }

        markElapsed(metrics, t0);

        if (Double.isInfinite(cost[goalIndex])) {
            return ShortestPathResult.unreachable(String.valueOf(start), String.valueOf(goal));
        }

        List<V> path = buildPathFromParents(startIndex, goalIndex, parent);
        if (path.isEmpty()) {
            return ShortestPathResult.unreachable(String.valueOf(start), String.valueOf(goal));
        }

        return ShortestPathResult.of(cost[goalIndex], pathToStrings(path));
    }

    // --bench
    public ShortestPathResult bidirectionalShortestPath(V start,
                                                        V goal,
                                                        SearchMetrics metrics) {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(goal, "goal");

        long t0 = System.nanoTime();

        if (!hasVertex(start) || !hasVertex(goal)) {
            markElapsed(metrics, t0);
            return ShortestPathResult.unreachable(String.valueOf(start), String.valueOf(goal));
        }

        if (start.equals(goal)) {
            markElapsed(metrics, t0);
            recordHeapInsert(metrics);
            recordHeapPoll(metrics);
            return ShortestPathResult.of(0.0, Collections.singletonList(String.valueOf(start)));
        }

        int startIndex = getIndex(start);
        int goalIndex = getIndex(goal);

        double[] forwardCost = new double[getSize()];
        double[] reverseCost = new double[getSize()];
        Arrays.fill(forwardCost, Double.POSITIVE_INFINITY);
        Arrays.fill(reverseCost, Double.POSITIVE_INFINITY);
        forwardCost[startIndex] = 0.0;
        reverseCost[goalIndex] = 0.0;

        int[] towardStartParent = new int[getSize()];
        int[] towardGoalParent = new int[getSize()];
        Arrays.fill(towardStartParent, -1);
        Arrays.fill(towardGoalParent, -1);

        PriorityQueue<VertexCost> forwardQueue = new PriorityQueue<>();
        PriorityQueue<VertexCost> reverseQueue = new PriorityQueue<>();
        forwardQueue.offer(new VertexCost(startIndex, 0.0));
        reverseQueue.offer(new VertexCost(goalIndex, 0.0));
        recordHeapInsert(metrics);
        recordHeapInsert(metrics);

        double best = Double.POSITIVE_INFINITY;
        int meeting = -1;

        while (!forwardQueue.isEmpty() || !reverseQueue.isEmpty()) {
            double peekForward = forwardQueue.isEmpty()
                    ? Double.POSITIVE_INFINITY
                    : forwardQueue.peek().cost;
            double peekReverse = reverseQueue.isEmpty()
                    ? Double.POSITIVE_INFINITY
                    : reverseQueue.peek().cost;

            if (best < Double.POSITIVE_INFINITY && !forwardQueue.isEmpty() && !reverseQueue.isEmpty()) {
                if (peekForward + peekReverse >= best) {
                    break;
                }
            }

            boolean expandForward = reverseQueue.isEmpty()
                    || (!forwardQueue.isEmpty() && peekForward <= peekReverse);

            if (expandForward) {
                if (forwardQueue.isEmpty()) {
                    continue;
                }

                VertexCost popped = forwardQueue.poll();
                recordHeapPoll(metrics);

                int u = popped.vertexIndex;
                if (Double.compare(forwardCost[u], popped.cost) != 0) {
                    continue;
                }

                double cross = forwardCost[u] + reverseCost[u];
                if (cross < best) {
                    best = cross;
                    meeting = u;
                }

                for (Edge edge : neighbors.get(u)) {
                    recordRelax(metrics);

                    int v = edge.v;
                    double candidate = forwardCost[u] + ((WeightedEdge) edge).weight;
                    if (!(candidate < forwardCost[v])) {
                        continue;
                    }

                    forwardCost[v] = candidate;
                    towardStartParent[v] = u;
                    forwardQueue.offer(new VertexCost(v, candidate));
                    recordHeapInsert(metrics);

                    double candidateCross = candidate + reverseCost[v];
                    if (candidateCross < best) {
                        best = candidateCross;
                        meeting = v;
                    }
                }

            } else {
                if (reverseQueue.isEmpty()) {
                    continue;
                }

                VertexCost popped = reverseQueue.poll();
                recordHeapPoll(metrics);

                int u = popped.vertexIndex;
                if (Double.compare(reverseCost[u], popped.cost) != 0) {
                    continue;
                }

                double cross = forwardCost[u] + reverseCost[u];
                if (cross < best) {
                    best = cross;
                    meeting = u;
                }

                for (Edge edge : neighbors.get(u)) {
                    recordRelax(metrics);

                    int v = edge.v;
                    double candidate = reverseCost[u] + ((WeightedEdge) edge).weight;
                    if (!(candidate < reverseCost[v])) {
                        continue;
                    }

                    reverseCost[v] = candidate;
                    towardGoalParent[v] = u;
                    reverseQueue.offer(new VertexCost(v, candidate));
                    recordHeapInsert(metrics);

                    double candidateCross = forwardCost[v] + candidate;
                    if (candidateCross < best) {
                        best = candidateCross;
                        meeting = v;
                    }
                }
            }
        }

        markElapsed(metrics, t0);

        if (!Double.isFinite(best) || meeting < 0) {
            return ShortestPathResult.unreachable(String.valueOf(start), String.valueOf(goal));
        }

        List<V> stitched = stitchBidirectionalPath(startIndex, goalIndex, meeting,
                towardStartParent, towardGoalParent);
        if (stitched.isEmpty()) {
            return ShortestPathResult.unreachable(String.valueOf(start), String.valueOf(goal));
        }

        return ShortestPathResult.of(pathCost(stitched), pathToStrings(stitched));
    }

    private List<V> stitchBidirectionalPath(int startIndex,
                                            int goalIndex,
                                            int meeting,
                                            int[] towardStartParent,
                                            int[] towardGoalParent) {
        List<V> head = new ArrayList<>();
        int currentIndex = meeting;

        while (currentIndex != -1) {
            head.add(getVertex(currentIndex));
            if (currentIndex == startIndex) {
                break;
            }
            currentIndex = towardStartParent[currentIndex];
        }

        if (head.isEmpty() || !head.get(head.size() - 1).equals(getVertex(startIndex))) {
            return Collections.emptyList();
        }

        Collections.reverse(head);
        List<V> path = new ArrayList<>(head);

        currentIndex = towardGoalParent[meeting];
        while (currentIndex != -1) {
            path.add(getVertex(currentIndex));
            if (currentIndex == goalIndex) {
                break;
            }
            currentIndex = towardGoalParent[currentIndex];
        }

        if (path.isEmpty() || !path.get(path.size() - 1).equals(getVertex(goalIndex))) {
            return Collections.emptyList();
        }

        return path;
    }

    private double pathCost(List<V> path) {
        double sum = 0.0;
        for (int i = 0; i + 1 < path.size(); i++) {
            int u = getIndex(path.get(i));
            int v = getIndex(path.get(i + 1));
            sum += getWeight(u, v);
        }
        return sum;
    }

    public List<UndirectedStem> distinctEdges() {
        List<UndirectedStem> stems = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (int u = 0; u < getSize(); u++) {
            V from = getVertex(u);
            for (Edge edge : neighbors.get(u)) {
                V to = getVertex(edge.v);
                String left = String.valueOf(from);
                String right = String.valueOf(to);
                String a = left.compareTo(right) <= 0 ? left : right;
                String b = left.compareTo(right) <= 0 ? right : left;
                String key = a + "|" + b;

                if (seen.add(key)) {
                    double weight = ((WeightedEdge) edge).weight;
                    stems.add(new UndirectedStem(a, b, weight));
                }
            }
        }

        return stems;
    }

    public static WeightedGraph<String> copyWithUniformEdgeWeight(WeightedGraph<String> source,
                                                                    double uniformWeight) {
        WeightedGraph<String> copy = new WeightedGraph<>();
        for (UndirectedStem stem : source.distinctEdges()) {
            copy.addUndirectedEdge(stem.a, stem.b, uniformWeight);
        }
        return copy;
    }

    public static final class UndirectedStem {

        public final String a;
        public final String b;
        public final double weight;

        public UndirectedStem(String a, String b, double weight) {
            this.a = a;
            this.b = b;
            this.weight = weight;
        }
    }

    public class ShortestPathTree extends SearchTree {

        private final double[] cost;

        public ShortestPathTree(int source,
                                int[] parent,
                                List<Integer> searchOrder,
                                double[] cost) {
            super(source, parent, searchOrder);
            this.cost = Arrays.copyOf(cost, cost.length);
        }

        public double getCost(int vertexIndex) {
            return cost[vertexIndex];
        }

        public void printAllPaths() {
            System.out.println("All shortest paths from " + vertices.get(getRoot()) + " are:");
            for (int i = 0; i < cost.length; i++) {
                printPath(i);
                System.out.println("(cost: " + cost[i] + ")");
            }
        }
    }

    private static final class VertexCost implements Comparable<VertexCost> {

        private final int vertexIndex;
        private final double cost;

        private VertexCost(int vertexIndex, double cost) {
            this.vertexIndex = vertexIndex;
            this.cost = cost;
        }

        @Override
        public int compareTo(VertexCost other) {
            int cmp = Double.compare(cost, other.cost);
            if (cmp != 0) {
                return cmp;
            }
            return Integer.compare(vertexIndex, other.vertexIndex);
        }
    }

    private static void recordRelax(SearchMetrics metrics) {
        if (metrics != null) {
            metrics.relaxAttempts++;
        }
    }

    private static void recordHeapInsert(SearchMetrics metrics) {
        if (metrics != null) {
            metrics.heapInsertions++;
        }
    }

    private static void recordHeapPoll(SearchMetrics metrics) {
        if (metrics != null) {
            metrics.priorityQueuePolls++;
        }
    }

    private static void markElapsed(SearchMetrics metrics, long t0) {
        if (metrics != null) {
            metrics.elapsedNanosAlgorithm = System.nanoTime() - t0;
        }
    }
}

package graph;

import model.Edge;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Queue;

public class UnweightedGraph<V> implements Graph<V> {

    protected final List<V> vertices = new ArrayList<>();
    protected final List<List<Edge>> neighbors = new ArrayList<>();

    public UnweightedGraph() {
    }

    @Override
    public int getSize() {
        return vertices.size();
    }

    @Override
    public List<V> getVertices() {
        return vertices;
    }

    @Override
    public V getVertex(int index) {
        return vertices.get(index);
    }

    @Override
    public int getIndex(V vertex) {
        return vertices.indexOf(vertex);
    }

    @Override
    public List<Integer> getNeighbors(int index) {
        List<Integer> result = new ArrayList<>();
        for (Edge edge : neighbors.get(index)) {
            result.add(edge.v);
        }
        return result;
    }

    @Override
    public int getDegree(int vertexIndex) {
        return neighbors.get(vertexIndex).size();
    }

    @Override
    public void printEdges() {
        for (int u = 0; u < neighbors.size(); u++) {
            System.out.print(getVertex(u) + " (" + u + "): ");
            for (Edge edge : neighbors.get(u)) {
                System.out.print("(" + getVertex(edge.u) + ", " + getVertex(edge.v) + ") ");
            }
            System.out.println();
        }
    }

    @Override
    public void clear() {
        vertices.clear();
        neighbors.clear();
    }

    @Override
    public boolean addVertex(V vertex) {
        if (vertices.contains(vertex)) {
            return false;
        }
        vertices.add(vertex);
        neighbors.add(new ArrayList<>());
        return true;
    }

    @Override
    public boolean addEdge(Edge edge) {
        if (edge.u < 0 || edge.u >= getSize() || edge.v < 0 || edge.v >= getSize()) {
            throw new IllegalArgumentException("Edge index out of range: (" + edge.u + ", " + edge.v + ")");
        }

        Edge forward = new Edge(edge.u, edge.v);
        Edge backward = new Edge(edge.v, edge.u);
        boolean added = false;

        if (!neighbors.get(edge.u).contains(forward)) {
            neighbors.get(edge.u).add(forward);
            added = true;
        }
        if (!neighbors.get(edge.v).contains(backward)) {
            neighbors.get(edge.v).add(backward);
            added = true;
        }
        return added;
    }

    @Override
    public boolean addEdge(int u, int v) {
        return addEdge(new Edge(u, v));
    }

    // DFS
    @Override
    public SearchTree dfs(int startIndex) {
        List<Integer> searchOrder = new ArrayList<>();
        int[] parent = new int[vertices.size()];
        for (int i = 0; i < parent.length; i++) {
            parent[i] = -1;
        }

        boolean[] visited = new boolean[vertices.size()];
        dfsRecursive(startIndex, parent, searchOrder, visited);
        return new SearchTree(startIndex, parent, searchOrder);
    }

    private void dfsRecursive(int vertex,
                              int[] parent,
                              List<Integer> searchOrder,
                              boolean[] visited) {
        searchOrder.add(vertex);
        visited[vertex] = true;

        for (Edge edge : neighbors.get(vertex)) {
            if (!visited[edge.v]) {
                parent[edge.v] = vertex;
                dfsRecursive(edge.v, parent, searchOrder, visited);
            }
        }
    }

    // BFS
    @Override
    public SearchTree bfs(int startIndex) {
        List<Integer> searchOrder = new ArrayList<>();
        int[] parent = new int[vertices.size()];
        for (int i = 0; i < parent.length; i++) {
            parent[i] = -1;
        }

        Queue<Integer> queue = new ArrayDeque<>();
        boolean[] visited = new boolean[vertices.size()];
        queue.offer(startIndex);
        visited[startIndex] = true;

        while (!queue.isEmpty()) {
            int current = queue.poll();
            searchOrder.add(current);

            for (Edge edge : neighbors.get(current)) {
                if (!visited[edge.v]) {
                    queue.offer(edge.v);
                    parent[edge.v] = current;
                    visited[edge.v] = true;
                }
            }
        }

        return new SearchTree(startIndex, parent, searchOrder);
    }

    // fewest hops between two nodes (--unit-weight-compare)
    public ShortestPathResult shortestPathByHopCount(V start,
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
            recordDequeue(metrics);
            return ShortestPathResult.of(0.0, pathToStrings(Collections.singletonList(start)));
        }

        int startIndex = getIndex(start);
        int goalIndex = getIndex(goal);

        int[] parent = new int[getSize()];
        for (int i = 0; i < parent.length; i++) {
            parent[i] = -1;
        }

        boolean[] visited = new boolean[getSize()];
        Queue<Integer> queue = new ArrayDeque<>();
        queue.offer(startIndex);
        visited[startIndex] = true;
        recordEnqueue(metrics);

        while (!queue.isEmpty()) {
            int current = queue.poll();
            recordDequeue(metrics);

            for (Edge edge : neighbors.get(current)) {
                recordRelax(metrics);

                int next = edge.v;
                if (visited[next]) {
                    continue;
                }

                visited[next] = true;
                parent[next] = current;

                if (next == goalIndex) {
                    queue.clear();
                    break;
                }

                queue.offer(next);
                recordEnqueue(metrics);
            }
        }

        markElapsed(metrics, t0);

        if (!visited[goalIndex]) {
            return ShortestPathResult.unreachable(String.valueOf(start), String.valueOf(goal));
        }

        List<V> path = buildPathFromParents(startIndex, goalIndex, parent);
        int hops = path.size() - 1;
        return ShortestPathResult.of(hops, pathToStrings(path));
    }

    protected List<V> buildPathFromParents(int startIndex, int goalIndex, int[] parent) {
        List<V> path = new ArrayList<>();
        int currentIndex = goalIndex;

        while (currentIndex != -1) {
            path.add(getVertex(currentIndex));
            if (currentIndex == startIndex) {
                break;
            }
            currentIndex = parent[currentIndex];
        }

        if (path.isEmpty() || !path.get(path.size() - 1).equals(getVertex(startIndex))) {
            return Collections.emptyList();
        }

        Collections.reverse(path);
        return path;
    }

    protected List<String> pathToStrings(List<V> path) {
        List<String> labels = new ArrayList<>(path.size());
        for (V vertex : path) {
            labels.add(String.valueOf(vertex));
        }
        return labels;
    }

    private static void recordRelax(SearchMetrics metrics) {
        if (metrics != null) {
            metrics.relaxAttempts++;
        }
    }

    private static void recordEnqueue(SearchMetrics metrics) {
        if (metrics != null) {
            metrics.heapInsertions++;
        }
    }

    private static void recordDequeue(SearchMetrics metrics) {
        if (metrics != null) {
            metrics.priorityQueuePolls++;
        }
    }

    private static void markElapsed(SearchMetrics metrics, long t0) {
        if (metrics != null) {
            metrics.elapsedNanosAlgorithm = System.nanoTime() - t0;
        }
    }

    public class SearchTree {

        private final int root;
        private final int[] parent;
        private final List<Integer> searchOrder;

        public SearchTree(int root, int[] parent, List<Integer> searchOrder) {
            this.root = root;
            this.parent = parent;
            this.searchOrder = new ArrayList<>(searchOrder);
        }

        public int getRoot() {
            return root;
        }

        public int getParent(int vertexIndex) {
            return parent[vertexIndex];
        }

        public List<Integer> getSearchOrder() {
            return Collections.unmodifiableList(searchOrder);
        }

        public int getNumberOfVerticesFound() {
            return searchOrder.size();
        }

        public List<V> getPath(int vertexIndex) {
            List<V> path = new ArrayList<>();
            int currentIndex = vertexIndex;

            while (currentIndex != -1) {
                path.add(vertices.get(currentIndex));
                currentIndex = parent[currentIndex];
            }

            return path;
        }

        public void printPath(int vertexIndex) {
            List<V> path = getPath(vertexIndex);
            System.out.print("A path from " + vertices.get(root) + " to " + vertices.get(vertexIndex) + ": ");
            for (int i = path.size() - 1; i >= 0; i--) {
                System.out.print(path.get(i) + " ");
            }
        }

        public void printTree() {
            System.out.println("Root is: " + vertices.get(root));
            System.out.print("Edges: ");
            for (int i = 0; i < parent.length; i++) {
                if (parent[i] != -1) {
                    System.out.print("(" + vertices.get(parent[i]) + ", " + vertices.get(i) + ") ");
                }
            }
            System.out.println();
        }
    }
}

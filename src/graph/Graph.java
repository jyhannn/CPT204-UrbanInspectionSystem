package graph;

import model.Edge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Graph {

    private final Map<String, List<Edge>> adjacency = new HashMap<>();

    /**
     * Undirected weighted edge: adds both directions to the adjacency list.
     */
    public void addUndirectedEdge(String from, String to, double weight) {
        adjacency.computeIfAbsent(from, k -> new ArrayList<>())
                .add(new Edge(to, weight));
        adjacency.computeIfAbsent(to, k -> new ArrayList<>())
                .add(new Edge(from, weight));
    }

    public List<Edge> neighbours(String vertex) {
        List<Edge> list = adjacency.get(vertex);
        if (list == null) {
            return Collections.emptyList();
        }
        return list;
    }

    public boolean hasVertex(String vertex) {
        return adjacency.containsKey(vertex);
    }

    public Set<String> vertices() {
        return adjacency.keySet();
    }

    /**
     * One entry per unordered pair (deduplicated via canonical key).
     */
    public List<UndirectedStem> distinctEdges() {

        List<UndirectedStem> out = new ArrayList<>();
        Set<String> keys = new HashSet<>();

        for (String u : adjacency.keySet()) {

            for (Edge e : neighbours(u)) {

                String v = e.getTo();
                String a = u.compareTo(v) <= 0 ? u : v;
                String b = u.compareTo(v) <= 0 ? v : u;
                String key = a + "|" + b;

                if (keys.add(key)) {

                    out.add(new UndirectedStem(a, b, e.getWeight()));
                }

            }

        }

        return out;

    }

    /**
     * Same vertices and edges as {@code source}, every undirected stem assigned {@code uniformWeight}.
     * Useful for “all edges equal cost” sanity checks (e.g. compare hop‑BFS vs Dijkstra with w≡1).
     */
    public static Graph copyWithUniformEdgeWeight(Graph source, double uniformWeight) {

        Graph copy = new Graph();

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

}

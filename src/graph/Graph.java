package graph;

import model.Edge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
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
}

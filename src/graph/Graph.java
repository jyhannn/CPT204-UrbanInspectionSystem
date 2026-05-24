package graph;

import model.Edge;

import java.util.List;

public interface Graph<V> {

    int getSize();

    List<V> getVertices();

    V getVertex(int index);

    int getIndex(V vertex);

    default boolean hasVertex(V vertex) {
        return getIndex(vertex) >= 0;
    }

    List<Integer> getNeighbors(int index);

    int getDegree(int vertexIndex);

    void printEdges();

    void clear();

    boolean addVertex(V vertex);

    boolean addEdge(int u, int v);

    boolean addEdge(Edge edge);

    UnweightedGraph<V>.SearchTree dfs(int startIndex);

    UnweightedGraph<V>.SearchTree bfs(int startIndex);
}

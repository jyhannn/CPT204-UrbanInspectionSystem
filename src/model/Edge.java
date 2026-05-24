package model;

public class Edge {

    public int u;
    public int v;

    public Edge(int u, int v) {
        this.u = u;
        this.v = v;
    }

    @Override
    public boolean equals(Object o) {
        Edge other = (Edge) o;
        return u == other.u && v == other.v;
    }
}

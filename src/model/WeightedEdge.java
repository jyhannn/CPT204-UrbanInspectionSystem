package model;

public class WeightedEdge extends Edge implements Comparable<WeightedEdge> {

    public double weight;

    public WeightedEdge(int u, int v, double weight) {
        super(u, v);
        this.weight = weight;
    }

    @Override
    public int compareTo(WeightedEdge edge) {
        return Double.compare(weight, edge.weight);
    }
}

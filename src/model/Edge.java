package model;

public class Edge {

    private final String to;
    private final double weight;

    public Edge(String to, double weight) {
        this.to = to;
        this.weight = weight;
    }

    public String getTo() {
        return to;
    }

    public double getWeight() {
        return weight;
    }
}

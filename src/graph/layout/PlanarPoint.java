package graph.layout;

/** Immutable 2D point for synthetic layout / heuristic. */
public final class PlanarPoint {

    public final double x;
    public final double y;

    public PlanarPoint(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public static double distance(PlanarPoint a, PlanarPoint b) {
        double dx = a.x - b.x;
        double dy = a.y - b.y;
        return Math.hypot(dx, dy);
    }
}

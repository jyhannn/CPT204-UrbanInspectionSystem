package graph.layout;

import graph.Graph;
import model.Edge;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Assigns planar coordinates derived from IDs and scales them so Euclidean distance
 * is pointwise bounded by weighted edge lengths ({@link #scalingFactor(Graph, Map)}
 * computes α such that weight ≥ α · euclid(edge) holds for sampled edges — then
 * h(u)=α·d_E(u,goal) is admissible for A* on non‑negative graphs).
 */
public final class SyntheticLayout {

    private static final int GRID_PERIOD = 40;
    private static final double CELL = 14.0;

    private SyntheticLayout() {
    }

    /** Grid placement: Ldddd → numeric suffix → staggered lattice. */
    public static Map<String, PlanarPoint> fromLocationIds(Graph graph) {

        Map<String, PlanarPoint> coords = new HashMap<>();
        for (String v : graph.vertices()) {
            coords.put(v, rawPoint(v));
        }
        return coords;
    }

    private static PlanarPoint rawPoint(String locationId) {

        int numeric = numericSuffix(locationId);
        double x = 40 + (numeric % GRID_PERIOD) * CELL + (numeric % 7) * 2.7;
        double y = 40 + (numeric / GRID_PERIOD) * CELL + ((numeric / 13) % 11) * 1.9;
        return new PlanarPoint(x, y);
    }

    private static int numericSuffix(String locationId) {

        try {
            if (locationId == null || locationId.length() <= 1) {
                return 0;
            }
            return Integer.parseInt(locationId.substring(1));
        } catch (NumberFormatException ignored) {

            String digits = locationId.replaceAll("\\D+", "");
            if (digits.isEmpty()) {

                int h = Objects.hash(locationId.toUpperCase(Locale.ROOT));
                return Math.abs(h % 4096);
            }

            try {
                return Integer.parseInt(digits);
            } catch (NumberFormatException ignored2) {

                int h = Objects.hash(locationId.toUpperCase(Locale.ROOT));
                return Math.abs(h % 4096);
            }
        }
    }

    /**
     * α = min over undirected edges of weight / Euclidean(to avoid h overestimating
     * the true shortest-path metric when straight-line underestimates winding routes).
     */
    public static double scalingFactor(Graph graph, Map<String, PlanarPoint> coords) {

        double bestAlpha = Double.POSITIVE_INFINITY;
        Set<String> seen = new HashSet<>();

        for (String u : graph.vertices()) {
            PlanarPoint pu = coords.get(u);
            if (pu == null) {
                continue;
            }

            for (Edge e : graph.neighbours(u)) {

                String v = e.getTo();
                PlanarPoint pv = coords.get(v);
                if (pv == null) {
                    continue;
                }

                String key = canonicalEdgeKey(u, v);
                if (!seen.add(key)) {
                    continue;
                }

                double dist = PlanarPoint.distance(pu, pv);
                double minEdgeMetric = Math.max(dist, 1e-9);
                double alpha = e.getWeight() / minEdgeMetric;
                bestAlpha = Math.min(bestAlpha, alpha);
            }
        }

        if (!Double.isFinite(bestAlpha)) {
            return 1.0;
        }

        if (bestAlpha <= 1e-12 || bestAlpha >= 1e9) {

            bestAlpha = 1e-9;
        }

        return bestAlpha;
    }

    private static String canonicalEdgeKey(String a, String b) {

        if (a.compareTo(b) <= 0) {

            return a + "|" + b;
        }

        return b + "|" + a;
    }

    /** Bounding box normalization + inset for canvas margins. */
    public static BoundingBox boundingBox(Collection<PlanarPoint> points) {

        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;

        for (PlanarPoint p : points) {
            minX = Math.min(minX, p.x);
            minY = Math.min(minY, p.y);
            maxX = Math.max(maxX, p.x);
            maxY = Math.max(maxY, p.y);
        }

        return new BoundingBox(minX, minY, maxX, maxY);
    }

    public static final class BoundingBox {

        public final double minX;
        public final double minY;
        public final double maxX;
        public final double maxY;

        BoundingBox(double minX, double minY, double maxX, double maxY) {
            this.minX = minX;
            this.minY = minY;
            this.maxX = maxX;
            this.maxY = maxY;
        }

        public double width() {
            return Math.max(1.0, maxX - minX);
        }

        public double height() {
            return Math.max(1.0, maxY - minY);
        }
    }
}

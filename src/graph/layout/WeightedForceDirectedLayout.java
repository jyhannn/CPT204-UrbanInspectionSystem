package graph.layout;

import graph.Graph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Weighted spring + repulsion layout. Desired geometric edge length scales <i>linearly</i> with
 * (weight / median weight), clamped to a bounded range — heavier CSV edges stretch farther on screen,
 * so low-cost routes tend to look more “economical” visually (still illustrative: no GIS points).
 *
 * <p>This is heuristic (local energy minimiser), not a global stress solver; still clearer than lattice IDs.
 */
public final class WeightedForceDirectedLayout {

    private WeightedForceDirectedLayout() {

    }

    /**
     * @param subgraph    graph to lay out (prefer ≤ ~500 vertices for interactive feel)
     * @param seedCoords  deterministic warm start (SyntheticLayout IDs is fine); missing vertices get jitter
     * @param iterations  simulation steps (~200–320 helps linear weight–length coupling settle)
     */
    public static Map<String, PlanarPoint> arrange(Graph subgraph,

                                                      Map<String, PlanarPoint> seedCoords,

                                                      int iterations) {

        List<String> vertices = new ArrayList<>(subgraph.vertices());

        Collections.sort(vertices);

        int n = vertices.size();

        Map<String, Integer> indexLookup = new HashMap<>();

        double[] xs = new double[n];

        double[] ys = new double[n];

        double spread = Math.sqrt(Math.max(n, 1)) * 6.0;

        for (int i = 0; i < n; i++) {

            String vid = vertices.get(i);

            indexLookup.put(vid, i);

            PlanarPoint seed = seedCoords.get(vid);

            if (seed != null) {

                xs[i] = seed.x;

                ys[i] = seed.y;

            } else {

                double jitter = (i % 97) * 0.371;

                xs[i] = Math.cos(i * 1.17) * spread + jitter;

                ys[i] = Math.sin(i * 1.17) * spread + jitter * 0.6;

            }

        }

        List<Graph.UndirectedStem> stems = subgraph.distinctEdges();

        List<Double> mass = new ArrayList<>();

        for (Graph.UndirectedStem stem : stems) {

            mass.add(Math.max(stem.weight, 1e-6));

        }

        double median = medianPositive(mass);

        double nominalSide = Math.sqrt(Math.max(n, 1)) * 25.8;

        double nominalArea = nominalSide * nominalSide;

        double separation = Math.sqrt(nominalArea / Math.max(n, 1));

        int steps = Math.max(iterations, 40);

        for (int t = 0; t < steps; t++) {

            double cooldown = Math.pow(1.0 - (t / (double) steps), 0.92);

            double[] fx = new double[n];

            double[] fy = new double[n];

            for (Graph.UndirectedStem stem : stems) {

                Integer ia = indexLookup.get(stem.a);

                Integer ib = indexLookup.get(stem.b);

                if ((ia == null) || (ib == null)) {

                    continue;

                }

                double dx = xs[ib] - xs[ia];

                double dy = ys[ib] - ys[ia];

                double dist = Math.hypot(dx, dy) + 1e-4;

                double ratio = stem.weight / median;

                double ideal = separation * clamp(ratio,

                        MIN_LEN_RATIO,

                        MAX_LEN_RATIO);

                double imbalance = dist - ideal;

                double refinement = REFINE_START + REFINE_SLOPE * (t / Math.max(steps - 1, 1));

                double magnitude = imbalance * ATTR_STRENGTH * refinement / Math.max(ideal, 1e-3);

                double ux = dx / dist;

                double uy = dy / dist;

                fx[ia] += ux * magnitude;

                fy[ia] += uy * magnitude;

                fx[ib] -= ux * magnitude;

                fy[ib] -= uy * magnitude;

            }

            double repulsiveGain = SEP_STRENGTH * cooldown;

            double charge = separation;

            if (charge < 14.0) {

                charge = 14.0;

            }

            for (int i = 0; i < n; i++) {

                for (int j = i + 1; j < n; j++) {

                    double dx = xs[j] - xs[i];

                    double dy = ys[j] - ys[i];

                    double distSq = dx * dx + dy * dy + EDGE_EPS;

                    double rep = repulsiveGain * (charge * charge) / distSq;

                    double dist = Math.sqrt(distSq);

                    double ux = dx / dist;

                    double uy = dy / dist;

                    fx[i] -= ux * rep;

                    fy[i] -= uy * rep;

                    fx[j] += ux * rep;

                    fy[j] += uy * rep;

                }

            }

            double maxHop = SEPARATION_CAP * cooldown + 8.0;

            for (int i = 0; i < n; i++) {

                double step = POSITION_STEP * cooldown;

                xs[i] += clamp(fx[i] * step, -maxHop, maxHop);

                ys[i] += clamp(fy[i] * step, -maxHop, maxHop);

            }

            if ((t % 15) == 0) {

                recentre(xs, ys);

            }

        }

        recentre(xs, ys);

        normalizeScale(xs, ys, 420.0);

        Map<String, PlanarPoint> map = new HashMap<>();

        for (int i = 0; i < n; i++) {

            map.put(vertices.get(i), new PlanarPoint(xs[i], ys[i]));

        }

        return map;

    }

    private static final double ATTR_STRENGTH = 0.98;

    private static final double SEP_STRENGTH = 0.105;

    private static final double POSITION_STEP = 1.92;

    private static final double SEPARATION_CAP = 20.8;

    private static final double EDGE_EPS = 2.5;

    /**
     * Multipliers on nominal vertex separation → target Euclidean length for an edge whose weight equals
     * the subgraph median ({@code ratio = 1} maps to roughly one grid unit after rescaling).
     */
    private static final double MIN_LEN_RATIO = 0.34;

    private static final double MAX_LEN_RATIO = 4.2;

    /** Ramps attraction over time so dense regions separate first, then edges snap nearer ideal lengths. */
    private static final double REFINE_START = 0.68;

    private static final double REFINE_SLOPE = 0.54;

    private static double clamp(double val, double lo, double hi) {

        return Math.max(lo, Math.min(hi, val));

    }

    private static void recentre(double[] xs, double[] ys) {

        double mx = 0.0;

        double my = 0.0;

        for (int i = 0; i < xs.length; i++) {

            mx += xs[i];

            my += ys[i];

        }

        if (xs.length > 0) {

            mx /= xs.length;

            my /= ys.length;

        }

        for (int i = 0; i < xs.length; i++) {

            xs[i] -= mx;

            ys[i] -= my;

        }

    }

    private static void normalizeScale(double[] xs, double[] ys, double targetSpread) {

        double maxReach = 0.0;

        for (int i = 0; i < xs.length; i++) {

            maxReach = Math.max(maxReach, Math.hypot(xs[i], ys[i]));

        }

        if (maxReach < 1e-6) {

            return;

        }

        double scaler = targetSpread / maxReach;

        for (int i = 0; i < xs.length; i++) {

            xs[i] *= scaler;

            ys[i] *= scaler;

        }

    }

    private static double medianPositive(List<Double> values) {

        if (values.isEmpty()) {

            return 1.0;

        }

        List<Double> copy = new ArrayList<>(values);

        Collections.sort(copy);

        double pick = copy.get(copy.size() / 2);

        if (!(pick > 0.0) || !(Double.isFinite(pick))) {

            return 1.0;

        }

        return pick;

    }

}

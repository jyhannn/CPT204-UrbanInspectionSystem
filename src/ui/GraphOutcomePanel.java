package ui;

import graph.Graph;
import graph.layout.PlanarPoint;
import graph.layout.SyntheticLayout;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Swing canvas: light background, thin solid route strokes, slight curve offset to ease overlap.
 */
public final class GraphOutcomePanel extends JPanel {

    private final Graph subgraph;

    private final Map<String, PlanarPoint> layoutProjected;

    private final List<List<String>> overlays;

    private final Map<String, String> roleLabels;

    private final List<String> overlayLegends;

    private final boolean[] overlayVisible;

    public GraphOutcomePanel(Graph subgraph,

                             Map<String, PlanarPoint> layout,

                             List<List<String>> overlays,

                             Map<String, String> roleLabels,

                             List<String> overlayLegend) {

        this.subgraph = Objects.requireNonNull(subgraph);

        this.layoutProjected = Map.copyOf(Objects.requireNonNull(layout));

        this.overlays = List.copyOf(Objects.requireNonNull(overlays));

        this.roleLabels = roleLabels == null ? Map.of() : Map.copyOf(roleLabels);

        if (overlayLegend == null || overlayLegend.isEmpty()) {

            List<String> auto = new ArrayList<>();

            for (int idx = 0; idx < this.overlays.size(); idx++) {

                auto.add("Route " + (idx + 1));

            }

            this.overlayLegends = List.copyOf(auto);

        } else {

            List<String> copy = new ArrayList<>(overlayLegend);

            while (copy.size() < this.overlays.size()) {

                copy.add("Route " + (copy.size() + 1));

            }

            this.overlayLegends = List.copyOf(copy.subList(0, this.overlays.size()));

        }

        this.overlayVisible = new boolean[this.overlays.size()];

        Arrays.fill(this.overlayVisible, true);

        setBackground(new Color(252, 253, 255));

        setDoubleBuffered(true);
    }

    public int overlayLayers() {

        return overlays.size();
    }

    public String overlayLabel(int idx) {

        return overlayLegends.get(idx);

    }

    public boolean overlayShown(int idx) {

        return overlayVisible[idx];

    }

    public void setOverlayShown(int idx, boolean on) {

        overlayVisible[idx] = on;

        repaint();

    }

    /**
     * BFS expansion around path vertices capped at {@code maxVertices}.
     */
    public static Graph extractNeighbourhood(Graph full,

                                             Iterable<String> anchors,

                                             int hopBudget,

                                             int maxVertices) {

        Set<String> keep = new HashSet<>();

        for (String anchor : anchors) {

            if (anchor != null && full.hasVertex(anchor)) {

                keep.add(anchor);

            }

        }

        Set<String> frontier = new HashSet<>(keep);

        int hops = Math.max(hopBudget, 0);

        outer:

        for (int layer = 0; layer < hops && (!frontier.isEmpty()); layer++) {

            Set<String> nextFrontier = new HashSet<>();

            for (String vertex : frontier) {

                if (keep.size() >= maxVertices) {

                    break outer;

                }

                for (model.Edge edge : full.neighbours(vertex)) {

                    if (keep.size() >= maxVertices) {

                        break outer;

                    }

                    String neighbour = edge.getTo();

                    if (!keep.contains(neighbour) && keep.add(neighbour)) {

                        nextFrontier.add(neighbour);

                    }

                    if (keep.size() >= maxVertices) {

                        break outer;

                    }

                }

            }

            frontier = nextFrontier;

        }

        Graph out = new Graph();

        for (Graph.UndirectedStem stem : full.distinctEdges()) {

            if (keep.contains(stem.a) && keep.contains(stem.b)) {

                out.addUndirectedEdge(stem.a, stem.b, stem.weight);

            }

        }

        return out;

    }

    public static Map<String, PlanarPoint> filterLayout(Graph subgraph,

                                                        Map<String, PlanarPoint> fullLayout) {

        Map<String, PlanarPoint> out = new HashMap<>();

        for (String v : subgraph.vertices()) {

            PlanarPoint p = fullLayout.get(v);

            if (p != null) {

                out.put(v, p);

            }

        }

        return out;

    }

    @Override

    protected void paintComponent(Graphics graphics) {

        super.paintComponent(graphics);

        Graphics2D g2 = (Graphics2D) graphics.create();

        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int widthPx = Math.max(getWidth(), 1);

        int heightPx = Math.max(getHeight(), 1);

        SyntheticLayout.BoundingBox box =
                SyntheticLayout.boundingBox(layoutProjected.values());

        Map<String, ViewPoint> view = normalize(layoutProjected, box,

                widthPx, heightPx, 80.0);

        g2.setColor(new Color(210, 216, 226));

        g2.setStroke(new BasicStroke(0.55f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));

        for (Graph.UndirectedStem stem : subgraph.distinctEdges()) {

            ViewPoint pa = view.get(stem.a);

            ViewPoint pb = view.get(stem.b);

            if (pa == null || pb == null) {

                continue;

            }

            g2.drawLine(pa.xRounded(), pa.yRounded(), pb.xRounded(), pb.yRounded());

        }

        Color[] palette = {

                new Color(230, 25, 50),

                new Color(238, 186, 0),

                new Color(16, 168, 70),

                new Color(30, 120, 255)

        };

        double radius = VIEW_NODE_RADIUS;

        g2.setStroke(new BasicStroke(1f));

        for (Map.Entry<String, ViewPoint> entry : view.entrySet()) {

            ViewPoint pt = entry.getValue();

            int cx = (int) Math.round(pt.x - radius);

            int cy = (int) Math.round(pt.y - radius);

            int diam = (int) Math.round(radius * 2);

            g2.setColor(new Color(71, 85, 105));

            g2.fillOval(cx, cy, diam, diam);

            g2.setColor(new Color(198, 208, 222));

            g2.drawOval(cx, cy, diam, diam);

        }

        for (int i = 0; i < overlays.size(); i++) {

            if ((!overlayVisible[i])) {

                continue;

            }

            paintOverlayVertexBands(g2,

                    view,

                    overlays.get(i),

                    palette[i % palette.length]);

        }

        for (int i = 0; i < overlays.size(); i++) {

            if ((!overlayVisible[i])) {

                continue;

            }

            Color base = palette[i % palette.length];

            PaintRouteStyle style = PaintRouteStyle.fromIndex(i);

            drawSlimRoute(g2,
                    overlays.get(i),

                    view,
                    base,

                    style,

                    i);

        }

        g2.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        for (Map.Entry<String, String> label : roleLabels.entrySet()) {

            ViewPoint pt = view.get(label.getKey());

            if (pt == null) {

                continue;

            }

            int shadowOx = 1;

            int shadowOy = 1;

            g2.setColor(new Color(235, 237, 243));

            g2.drawString(label.getValue(),
                    (int) pt.x + 6 + shadowOx,
                    (int) pt.y + 16 + shadowOy);

            g2.setColor(new Color(30, 41, 59));

            g2.drawString(label.getValue(),
                    (int) pt.x + 6,

                    (int) pt.y + 16);

        }

        g2.dispose();

    }

    private enum PaintRouteStyle {

        STANDARD,

        PHASE,

        EDGE;

        static PaintRouteStyle fromIndex(int index) {

            return switch (index % 3) {

                case 1 -> PHASE;
                case 2 -> EDGE;
                default -> STANDARD;

            };

        }

    }

    private void paintOverlayVertexBands(Graphics2D gfx,

                                         Map<String, ViewPoint> viewCoords,

                                         List<String> route,

                                         Color routeColour) {

        if (route == null) {

            return;

        }

        double outer = VIEW_NODE_RADIUS + ROUTE_VERTEX_RING_EXTRA;

        int d = (int) Math.round(outer * 2);

        gfx.setStroke(new BasicStroke(2.85f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        gfx.setColor(new Color(routeColour.getRed(),

                routeColour.getGreen(),

                routeColour.getBlue(),

                232));

        for (String vid : route) {

            ViewPoint p = viewCoords.get(vid);

            if (p == null) {

                continue;

            }

            gfx.drawOval((int) Math.round(p.x - outer),

                    (int) Math.round(p.y - outer),

                    d,

                    d);

        }

    }

    /** Thin solid route with gentle curvature to separate coincident polylines on light backgrounds. */

    private void drawSlimRoute(Graphics2D gfx,

                               List<String> route,

                               Map<String, ViewPoint> viewCoords,

                               Color colour,

                               PaintRouteStyle style,

                               int overlayIndex) {

        if (route == null || route.size() < 2) {

            return;

        }

        Path2D.Float path = curvedPath(route, viewCoords, style, overlayIndex);

        if (path == null) {

            return;

        }

        gfx.setStroke(new BasicStroke(ROUTE_CONTRAST_RIM,

                BasicStroke.CAP_ROUND,

                BasicStroke.JOIN_ROUND));

        gfx.setColor(new Color(255, 255, 255, 230));

        gfx.draw(path);

        gfx.setColor(colour);

        gfx.setStroke(new BasicStroke(ROUTE_STROKE,

                BasicStroke.CAP_ROUND,

                BasicStroke.JOIN_ROUND));

        gfx.draw(path);

    }

    private static final float ROUTE_CONTRAST_RIM = 2.55f;

    private static final float ROUTE_STROKE = 1.35f;

    private static final double VIEW_NODE_RADIUS = 5.45;

    private static final double ROUTE_VERTEX_RING_EXTRA = 3.95;

    private Path2D.Float curvedPath(List<String> route,

                                      Map<String, ViewPoint> viewCoords,

                                      PaintRouteStyle ribbonStyle,

                                      int overlayIndex) {

        Path2D.Float pathCurve = new Path2D.Float();

        ViewPoint starter = viewCoords.get(route.get(0));

        if (starter == null) {

            return null;

        }

        pathCurve.moveTo(starter.x, starter.y);

        int hopSign = ribbonStyle.ordinal() % 2 == 0 ? 1 : -1;

        double offsetBase =
                ROUTE_SIDE_OFFSET_BASE + ROUTE_SIDE_OFFSET_STEP * Math.max(overlayIndex, 0);

        double laneBias = (overlayIndex - 1.0) * 15.2;

        for (int idx = 0; idx + 1 < route.size(); idx++) {

            ViewPoint a = viewCoords.get(route.get(idx));

            ViewPoint b = viewCoords.get(route.get(idx + 1));

            if (a == null || b == null) {

                continue;

            }

            double vx = b.x - a.x;

            double vy = b.y - a.y;

            double length = Math.hypot(vx, vy);

            double nx = vx / Math.max(length, 1e-4);

            double ny = vy / Math.max(length, 1e-4);

            double perpendicularX = (-ny);

            double perpendicularY = nx;

            int flipWave = ((((idx + ribbonStyle.ordinal()) & 1) == 0) ? 1 : -1)

                    * hopSign;

            double bump = ROUTE_SIDE_OFFSET_BIAS * offsetBase;

            double midX = (a.x + b.x) / 2.0 + perpendicularX * (bump * flipWave + laneBias);

            double midY = (a.y + b.y) / 2.0 + perpendicularY * (bump * flipWave + laneBias);

            pathCurve.quadTo(midX,

                    midY,

                    b.x,

                    b.y);

        }

        return pathCurve;

    }

    private static final double ROUTE_SIDE_OFFSET_BASE = 20.0;

    private static final double ROUTE_SIDE_OFFSET_BIAS = 0.39;

    private static final double ROUTE_SIDE_OFFSET_STEP = 10.0;

    private static Map<String, ViewPoint> normalize(Map<String, PlanarPoint> coords,

                                                    SyntheticLayout.BoundingBox bbox,

                                                    int canvasW,

                                                    int canvasH,

                                                    double margin) {

        Map<String, ViewPoint> projected = new HashMap<>();

        double scale =
                Math.min((canvasW - 2 * margin) / bbox.width(),

                        (canvasH - 2 * margin) / bbox.height());

        double ox = margin - bbox.minX * scale;

        double oy = margin - bbox.minY * scale;

        for (Map.Entry<String, PlanarPoint> entry : coords.entrySet()) {

            PlanarPoint planar = entry.getValue();

            double xv = planar.x * scale + ox;

            double yv = planar.y * scale + oy;

            projected.put(entry.getKey(), new ViewPoint(xv, yv));

        }

        return projected;

    }

    private static final class ViewPoint {

        private final double x;

        private final double y;

        private ViewPoint(double x, double y) {

            this.x = x;

            this.y = y;

        }

        private int xRounded() {

            return (int) Math.round(x);

        }

        private int yRounded() {

            return (int) Math.round(y);

        }

    }

}

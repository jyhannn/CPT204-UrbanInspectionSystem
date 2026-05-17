package ui;

import graph.Graph;
import graph.ShortestPathResult;
import service.GraphService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.List;

/**
 * Ad hoc shortest-path query: weighted Dijkstra legs joined in fixed waypoint order (same semantics as Task B
 * Case&nbsp;3/4). Optional schematic preview runs heavy layout off the EDT to avoid freezing this window.
 */
public final class PathQueryFrame extends JFrame {

    private static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 13);

    private final Graph graph;

    private final JTextField fromField;

    private final JTextField toField;

    private final JTextArea waypointArea;

    private final JTextArea resultArea;

    private final JButton computeButton;

    private final JButton previewButton;

    private ShortestPathResult lastResult;

    private PathQueryFrame(Graph graph) {

        super("Shortest path query");

        this.graph = graph;

        this.fromField = new JTextField(18);

        this.toField = new JTextField(18);

        this.waypointArea = new JTextArea(4, 22);

        this.waypointArea.setLineWrap(false);

        this.waypointArea.setFont(MONO);

        this.resultArea = new JTextArea(10, 32);

        this.resultArea.setEditable(false);

        this.resultArea.setFont(MONO);

        this.computeButton = new JButton("Compute path");

        this.previewButton = new JButton("Preview schematic…");

        this.previewButton.setEnabled(false);

        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel form = buildFormPanel();

        form.setBorder(BorderFactory.createEmptyBorder(10, 12, 0, 12));

        JScrollPane resultScroll = new JScrollPane(resultArea);

        resultScroll.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12),
                BorderFactory.createLineBorder(new Color(226, 232, 240))));

        resultScroll.getViewport().setBackground(Color.WHITE);

        JPanel buttons = buildButtonRow();

        buttons.setBorder(BorderFactory.createEmptyBorder(8, 12, 12, 12));

        setLayout(new BorderLayout(8, 8));

        add(form, BorderLayout.NORTH);

        add(resultScroll, BorderLayout.CENTER);

        add(buttons, BorderLayout.SOUTH);

        computeButton.addActionListener(event -> runCompute());

        previewButton.addActionListener(event -> runPreview());

    }

    public static void launch(Graph graph) {

        if (GraphicsEnvironment.isHeadless()) {

            System.out.println("(Query UI skipped — headless JVM. Run locally with GUI to open this window.)");

            return;

        }

        Graph g = graph;

        SwingUtilities.invokeLater(() -> {

            PathQueryFrame frame = new PathQueryFrame(g);

            frame.pack();

            frame.setMinimumSize(new Dimension(520, 420));

            frame.setLocationRelativeTo(null);

            frame.setVisible(true);

        });

    }

    private JPanel buildFormPanel() {

        JPanel p = new JPanel(new GridBagLayout());

        GridBagConstraints c = new GridBagConstraints();

        c.anchor = GridBagConstraints.WEST;

        c.fill = GridBagConstraints.HORIZONTAL;

        c.insets = new Insets(2, 0, 2, 8);

        c.gridx = 0;

        c.gridy = 0;

        c.weightx = 0;

        c.gridwidth = 1;

        p.add(new JLabel("From (location ID):"), c);

        c.gridy = 1;

        p.add(new JLabel("To (location ID):"), c);

        c.gridx = 1;

        c.gridy = 0;

        c.weightx = 1;

        p.add(fromField, c);

        c.gridy = 1;

        p.add(toField, c);

        c.gridx = 0;

        c.gridy = 2;

        c.gridwidth = 2;

        c.weightx = 1;

        String viaExplain = "<html><body style=\"font-family:sans-serif;\">"
                + "<b>Via stops</b> (optional)<hr style=\"margin:2px;border:none;height:1px;color:#cbd5e1;\">"
                + "<span style=\"color:#64748b;font-size:11px;\">"
                + "Separate multiple IDs with a <strong>comma</strong>, a <strong>semicolon (;)</strong>, or a "
                + "<strong>new line</strong>; earlier entries are visited sooner."
                + "</span></body></html>";

        JLabel viaLabel = new JLabel(viaExplain);

        p.add(viaLabel, c);

        c.gridy = 3;

        c.weighty = 1;

        c.fill = GridBagConstraints.BOTH;

        JScrollPane wScroll = new JScrollPane(waypointArea);

        wScroll.setPreferredSize(new Dimension(320, 88));

        p.add(wScroll, c);

        return p;

    }

    private JPanel buildButtonRow() {

        JPanel row = new JPanel(new GridLayout(1, 2, 8, 0));

        Color bg = new Color(252, 253, 255);

        row.setBackground(bg);

        row.add(computeButton);

        row.add(previewButton);

        return row;

    }

    private void runCompute() {

        String from = fromField.getText();

        String to = toField.getText();

        if (from == null || from.trim().isEmpty() || to == null || to.trim().isEmpty()) {

            JOptionPane.showMessageDialog(this,
                    "Enter both origin and destination location IDs.", "Missing values",

                    JOptionPane.WARNING_MESSAGE);

            return;

        }

        List<String> waypoints = parseWaypointTokens(waypointArea.getText());

        String validation = validateExistence(graph, from.trim(), to.trim(), waypoints);

        if (validation != null) {

            JOptionPane.showMessageDialog(this, validation, "Unknown vertex",

                    JOptionPane.WARNING_MESSAGE);

            resultArea.setText(validation);

            lastResult = null;

            previewButton.setEnabled(false);

            return;

        }

        ShortestPathResult outcome = GraphService.shortestPathViaWaypoints(graph,

                from,

                to,

                waypoints);

        lastResult = outcome;

        if (!outcome.isReachable()) {

            previewButton.setEnabled(false);

            StringBuilder sb = new StringBuilder();

            sb.append("No weighted path respecting the waypoint order exists on this graph.\n\n");

            if (!waypoints.isEmpty()) {

                sb.append("Chain tried: ");

                sb.append(from.trim());

                for (String w : waypoints) {

                    sb.append(" → ");

                    sb.append(w);

                }

                sb.append(" → ");

                sb.append(to.trim());

                sb.append("\n");

            }

            resultArea.setText(sb.toString());

            return;

        }

        previewButton.setEnabled(true);

        renderResult(outcome);

    }

    private void renderResult(ShortestPathResult outcome) {

        List<String> path = outcome.getNodes();

        String text = String.join("\n",

                "Total cost (sum of CSV edge weights): " + formatCost(outcome.getTotalCost()),
                "",
                "Path:",
                String.join(" → ", path),
                "",
                "(" + path.size() + " vertices)");

        resultArea.setText(text);

        resultArea.setCaretPosition(0);

    }

    private static String formatCost(double total) {

        return String.format(java.util.Locale.ROOT, "%.6f", total);

    }

    private void runPreview() {

        if ((lastResult == null) || (!lastResult.isReachable())) {

            JOptionPane.showMessageDialog(this,

                    "Compute a reachable route before opening the schematic.", "Nothing to preview",

                    JOptionPane.WARNING_MESSAGE);

            return;

        }

        if (GraphicsEnvironment.isHeadless()) {

            JOptionPane.showMessageDialog(this,

                    "Swing preview requires a desktop JVM.", "Headless",

                    JOptionPane.WARNING_MESSAGE);

            return;

        }

        final ShortestPathResult snapshot = lastResult;

        computeButton.setEnabled(false);

        previewButton.setEnabled(false);

        SwingWorker<GraphService.PreparedRoutePreview, Void> worker = new SwingWorker<>() {

            @Override
            protected GraphService.PreparedRoutePreview doInBackground() {

                return GraphService.prepareQueryRoutePreview(graph, snapshot);

            }

            @Override
            protected void done() {

                computeButton.setEnabled(true);

                previewButton.setEnabled(true);

                try {

                    GraphService.PreparedRoutePreview pack = get();

                    if (pack == null) {

                        JOptionPane.showMessageDialog(PathQueryFrame.this,

                                "Preview data is unavailable (route not reachable).", "Preview failed",

                                JOptionPane.ERROR_MESSAGE);

                        return;

                    }

                    GraphService.showPreparedRoutePreview(pack);

                } catch (Exception ex) {

                    JOptionPane.showMessageDialog(PathQueryFrame.this,

                            "Preview failed: " + ex.getMessage(),
                            "Layout error",

                            JOptionPane.ERROR_MESSAGE);

                }

            }

        };

        worker.execute();

    }

    /** @return {@code null} when every id exists in {@code paths.csv} topology */
    private static String validateExistence(Graph g, String origin, String target, List<String> waypoints) {

        List<String> chain = new ArrayList<>();

        chain.add(origin);

        chain.addAll(waypoints);

        chain.add(target);

        List<String> missing = new ArrayList<>();

        for (String key : chain) {

            if (key.isEmpty() || !g.hasVertex(key)) {

                missing.add(key.isEmpty() ? "(empty)" : key);

            }

        }

        if (missing.isEmpty()) {

            return null;

        }

        return "These identifiers are absent from paths.csv topology: " + String.join(", ", missing);

    }

    private static List<String> parseWaypointTokens(String blob) {

        List<String> out = new ArrayList<>();

        if (blob == null || blob.isBlank()) {

            return out;

        }

        String[] chunks = blob.split("[,;\n\r]+");

        for (String raw : chunks) {

            if (raw == null) {

                continue;

            }

            String trimmed = raw.trim();

            if (trimmed.isEmpty()) {

                continue;

            }

            out.add(trimmed);

        }

        return out;

    }

}

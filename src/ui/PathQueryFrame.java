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
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.GraphicsEnvironment;
import util.PathQueryTokens;

import java.util.List;

/**
 * Window for choosing start, end, and optional stops; each section of the route uses weighted shortest paths (same rules
 * as Task B cases 3 and 4).
 */
public final class PathQueryFrame extends JFrame {

    private static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 13);

    private final Graph graph;

    private final JTextField fromField;

    private final JTextField toField;

    private final JTextArea waypointArea;

    private final JTextArea resultArea;

    private final JButton computeButton;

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

        JPanel row = new JPanel();

        Color bg = new Color(252, 253, 255);

        row.setBackground(bg);

        row.add(computeButton);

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

        List<String> waypoints = PathQueryTokens.parseWaypointTokens(waypointArea.getText());

        String validation = PathQueryTokens.validateChain(graph, from.trim(), to.trim(), waypoints);

        if (validation != null) {

            JOptionPane.showMessageDialog(this, validation, "Unknown vertex",

                    JOptionPane.WARNING_MESSAGE);

            resultArea.setText(validation);

            return;

        }

        ShortestPathResult outcome = GraphService.shortestPathViaWaypoints(graph,

                from,

                to,

                waypoints);

        if (!outcome.isReachable()) {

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

}

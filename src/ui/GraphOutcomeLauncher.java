package ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;

public final class GraphOutcomeLauncher {

    /** Shown above the canvas unless {@link #show(GraphOutcomePanel, String, String)} overrides it. */
    public static final String DEFAULT_BANNER_HTML = "<html>"
            + "<div style=\"font-family:sans-serif;padding:12px;color:#334155;background:#f8fafc;\">"
            + "<b>No map / GPS</b>: <code>paths.csv</code> only encodes topology + numeric weights "
            + "(no lat/lon or x/&nbsp;y). Positions here are synthesized so you can <i>tell routes apart</i>; "
            + "straightness or drawn length ≠ real shortest distance.<br>"
            + "<b>Layout</b>: SyntheticLayout ID lattice seeds the subgraph vertices, "
            + "then weighted springs + repulsion refine positions (ideal edge lengths ∝ CSV weights).<br>"
            + "<b>What “shortest” means here</b>: minimizes the sum of CSV weights along edges; authoritative "
            + "<code>Total&nbsp;cost</code> figures print in the terminal for each Case.<br>"
            + "<b>Reading the drawing</b>: faint grey strokes = subgraph edges; saturated ribbons = Cases 2–4; "
            + "matching bright rings = every vertex on that coloured route (follow ring order). Uncheck to isolate.<br>"
            + "</div></html>";

    /** Custom-query preview window (single overlay). */
    public static final String QUERY_ROUTE_BANNER_HTML = "<html>"
            + "<div style=\"font-family:sans-serif;padding:12px;color:#334155;background:#f8fafc;\">"
            + "<b>Ad hoc preview</b>: same schematic layout as Task B — <b>not</b> geographic. "
            + "Highlighted ribbon = weighted shortest concatenation respecting your waypoint order.<br>"
            + "<code>paths.csv</code> has no coordinates; optimality uses CSV edge weights (see Total cost in the "
            + "query window). Uncheck overlays if several routes are layered later.<br>"
            + "</div></html>";

    private GraphOutcomeLauncher() {

    }

    public static void show(GraphOutcomePanel panel, String headline) {

        show(panel, headline, null);
    }

    /**
     * @param bannerHtml if {@code null}, {@link #DEFAULT_BANNER_HTML} is used
     */
    public static void show(GraphOutcomePanel panel, String headline, String bannerHtml) {

        SwingUtilities.invokeLater(() -> launch(panel, headline, bannerHtml));
    }

    private static void launch(GraphOutcomePanel canvas, String headline, String bannerHtml) {

        JFrame frame = new JFrame(headline);

        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        frame.getContentPane().setBackground(Color.WHITE);

        String html = bannerHtml == null ? DEFAULT_BANNER_HTML : bannerHtml;

        JLabel banner = new JLabel(html);

        banner.setBorder(BorderFactory.createEmptyBorder(6, 8, 4, 8));

        frame.add(banner, BorderLayout.NORTH);

        canvas.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));

        JScrollPane scroll = new JScrollPane(canvas);

        scroll.getViewport().setBackground(Color.WHITE);

        scroll.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240)));

        frame.add(scroll, BorderLayout.CENTER);

        JPanel south = routeToggleStrip(canvas);

        south.setBackground(Color.WHITE);

        south.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        frame.add(south, BorderLayout.SOUTH);

        frame.setSize(1260, 860);

        frame.setLocationRelativeTo(null);

        frame.setVisible(true);
    }

    private static JPanel routeToggleStrip(GraphOutcomePanel canvas) {

        JPanel strip = new JPanel();

        strip.setLayout(new BoxLayout(strip, BoxLayout.Y_AXIS));

        strip.add(new JLabel("Visible routes"));

        strip.add(Box.createVerticalStrut(6));

        for (int i = 0; i < canvas.overlayLayers(); i++) {

            int slot = i;

            JCheckBox toggle = new JCheckBox(canvas.overlayLabel(slot),

                    canvas.overlayShown(slot));

            toggle.addActionListener(event ->
                    canvas.setOverlayShown(slot, toggle.isSelected()));

            toggle.setAlignmentX(JPanel.LEFT_ALIGNMENT);

            strip.add(toggle);

        }

        return strip;

    }

}

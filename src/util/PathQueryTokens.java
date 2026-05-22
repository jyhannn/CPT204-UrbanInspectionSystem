package util;

import graph.Graph;

import java.util.ArrayList;
import java.util.List;

/**
 * Helpers for parsing intermediate stops and checking location IDs against the road graph (Swing UI and command-line entry).
 */
public final class PathQueryTokens {

    private PathQueryTokens() {
    }

    /**
     * Splits comma / semicolon / newline separated waypoint tokens (same rules as {@code PathQueryFrame}).
     */
    public static List<String> parseWaypointTokens(String blob) {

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

    /**
     * @return {@code null} when every identifier exists as a vertex in {@code graph}
     */
    public static String validateChain(Graph graph, String origin, String target, List<String> waypoints) {

        List<String> chain = new ArrayList<>();

        chain.add(origin);

        chain.addAll(waypoints);

        chain.add(target);

        List<String> missing = new ArrayList<>();

        for (String key : chain) {

            if (key.isEmpty() || !graph.hasVertex(key)) {

                missing.add(key.isEmpty() ? "(empty)" : key);

            }

        }

        if (missing.isEmpty()) {

            return null;

        }

        return "These identifiers are absent from paths.csv topology: " + String.join(", ", missing);

    }

}

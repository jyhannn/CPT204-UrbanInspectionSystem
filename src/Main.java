import graph.Graph;
import graph.ShortestPathResult;
import model.Location;
import service.GraphService;
import service.SortingService;
import ui.PathQueryFrame;
import util.CSVReader;
import util.PathQueryTokens;
import sort.QuickSortLastPivot;
import sort.QuickSortMiddlePivot;
import sort.Sorter;

import java.util.List;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        List<Location> datasetA =
                CSVReader.readCandidates("data/candidates_A.csv");

        List<Location> datasetB =
                CSVReader.readCandidates("data/candidates_B.csv");

        List<Location> datasetC =
                CSVReader.readCandidates("data/candidates_C.csv");

        Graph roadNetwork = CSVReader.readPaths("data/paths.csv");

        Sorter lastPivot = new QuickSortLastPivot();
        Sorter middlePivot = new QuickSortMiddlePivot();

        runExperiment("Dataset A", datasetA, lastPivot, middlePivot);
        runExperiment("Dataset B", datasetB, lastPivot, middlePivot);
        runExperiment("Dataset C", datasetC, lastPivot, middlePivot);

        GraphService.runTaskB(roadNetwork, datasetA, datasetB, datasetC, opt(args, "--bench"));

        if (opt(args, "--unit-weight-compare")) {

            GraphService.printCase2UnitWeightVersusHopBfs(roadNetwork, datasetA);

        }

        if (opt(args, "--console-query")) {

            interactiveRoutes(roadNetwork);

        }

        if (opt(args, "--query")) {

            PathQueryFrame.launch(roadNetwork);

        }

    }

    /** True when {@code args} contains this flag (ignore case). */
    private static boolean opt(String[] args, String flag) {

        for (String t : args) {

            if (flag.equalsIgnoreCase(t)) {

                return true;

            }

        }

        return false;

    }

    private static void interactiveRoutes(Graph graph) {

        System.out.println();
        System.out.println("Type location IDs from paths.csv. Leave \"From\" empty to quit.");
        System.out.println("Stops in between: commas, semicolons, or new lines — order is the order you visit them.");
        System.out.println();

        Scanner scanner = new Scanner(System.in);

        while (true) {

            System.out.print("From: ");

            String fromLine = scanner.hasNextLine() ? scanner.nextLine() : "";

            if (fromLine == null || fromLine.isBlank()) {

                break;

            }

            System.out.print("To:   ");

            String toLine = scanner.hasNextLine() ? scanner.nextLine() : "";

            if (toLine == null || toLine.isBlank()) {

                System.err.println("(No destination — skipped.)");

                continue;

            }

            System.out.print("Via:  ");

            String viaLine = scanner.hasNextLine() ? scanner.nextLine() : "";

            List<String> via = PathQueryTokens.parseWaypointTokens(viaLine == null ? "" : viaLine);

            printRouteResult(graph, fromLine, toLine, via);

        }

    }

    private static void printRouteResult(Graph graph,
                                         String from,
                                         String to,
                                         List<String> via) {

        String validation = PathQueryTokens.validateChain(graph, from.trim(), to.trim(), via);

        if (validation != null) {

            System.out.println(validation);

            System.out.println();

            return;

        }

        ShortestPathResult outcome =
                GraphService.shortestPathViaWaypoints(graph, from.trim(), to.trim(), via);

        GraphService.printPathQueryResult(graph, "Shortest path", outcome);

    }

    private static void runExperiment(String datasetName,
                                      List<Location> dataset,
                                      Sorter lastPivot,
                                      Sorter middlePivot) {

        SortingService.processDatasetWithPivotComparison(
                datasetName,
                dataset,
                lastPivot,
                middlePivot
        );
    }
}

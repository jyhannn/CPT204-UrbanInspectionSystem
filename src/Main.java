import ui.PathQueryFrame;
import graph.Graph;
import model.Location;
import service.GraphService;
import service.SortingService;
import util.CSVReader;
import sort.QuickSortLastPivot;
import sort.QuickSortMiddlePivot;
import sort.Sorter;

import java.util.List;

public class Main {

    public static void main(String[] args) {

        // Load datasets
        List<Location> datasetA =
                CSVReader.readCandidates("data/candidates_A.csv");

        List<Location> datasetB =
                CSVReader.readCandidates("data/candidates_B.csv");

        List<Location> datasetC =
                CSVReader.readCandidates("data/candidates_C.csv");

        Graph roadNetwork = CSVReader.readPaths("data/paths.csv");

        // Pivot strategies (experimental variables)
        Sorter lastPivot = new QuickSortLastPivot();
        Sorter middlePivot = new QuickSortMiddlePivot();

        // Run experiments (controlled comparison)
        runExperiment("Dataset A", datasetA, lastPivot, middlePivot);
        runExperiment("Dataset B", datasetB, lastPivot, middlePivot);
        runExperiment("Dataset C", datasetC, lastPivot, middlePivot);

        GraphService.runTaskB(roadNetwork,
                datasetA,
                datasetB,
                datasetC,
                visualFlag(args),
                fancyBenchmarkFlag(args));

        if (queryUiFlag(args)) {

            PathQueryFrame.launch(roadNetwork);

        }

    }

    private static boolean visualFlag(String[] cli) {

        for (String token : cli) {

            if ("--visual".equalsIgnoreCase(token)) {

                return true;

            }

        }

        return false;

    }

    private static boolean fancyBenchmarkFlag(String[] cli) {

        for (String token : cli) {

            if ("--bench".equalsIgnoreCase(token)) {

                return true;

            }

        }

        return false;

    }

    private static boolean queryUiFlag(String[] cli) {

        for (String token : cli) {

            if ("--query".equalsIgnoreCase(token)) {

                return true;

            }

        }

        return false;

    }

    private static void runExperiment(String datasetName,
                                      List<Location> dataset,
                                      Sorter lastPivot,
                                      Sorter middlePivot) {

        // Run service with both pivot strategies
        SortingService.processDatasetWithPivotComparison(
                datasetName,
                dataset,
                lastPivot,
                middlePivot
        );
    }
}

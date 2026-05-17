package service;

import model.Location;
import sort.*;
import util.Timer;

import java.util.ArrayList;
import java.util.List;

public class SortingService {

    // Benchmark configuration
    private static final int WARMUP_RUNS = 50;
    private static final int BENCHMARK_RUNS = 100;

    public static List<Location> getTop10(List<Location> sortedList) {

        List<Location> top10 = new ArrayList<>();

        for (int i = 0; i < 10 && i < sortedList.size(); i++) {
            top10.add(sortedList.get(i));
        }

        return top10;
    }

    public static void processDatasetWithPivotComparison(
            String datasetName,
            List<Location> originalList,
            Sorter lastPivot,
            Sorter middlePivot) {

        System.out.println("\n==================================================");
        System.out.println("Dataset: " + datasetName);
        System.out.println("==================================================");

        Sorter bubbleSort = new BubbleSort();
        Sorter mergeSort = new MergeSort();

        // =========================
        // Runtime measurement (ns)
        // =========================

        double bubbleTimeNs =
                Timer.measureAverageRuntime(
                        bubbleSort,
                        originalList,
                        WARMUP_RUNS,
                        BENCHMARK_RUNS
                );

        double mergeTimeNs =
                Timer.measureAverageRuntime(
                        mergeSort,
                        originalList,
                        WARMUP_RUNS,
                        BENCHMARK_RUNS
                );

        double lastTimeNs =
                Timer.measureAverageRuntime(
                        lastPivot,
                        originalList,
                        WARMUP_RUNS,
                        BENCHMARK_RUNS
                );

        double middleTimeNs =
                Timer.measureAverageRuntime(
                        middlePivot,
                        originalList,
                        WARMUP_RUNS,
                        BENCHMARK_RUNS
                );

        // =========================
        // Output baseline algorithms
        // =========================

        System.out.println("Sorting Performance (ns):");

        System.out.printf("%-25s : %.2f ns%n",
                bubbleSort.getAlgorithmName(),
                bubbleTimeNs);

        System.out.printf("%-25s : %.2f ns%n",
                mergeSort.getAlgorithmName(),
                mergeTimeNs);

        System.out.println();

        // =========================
        // Pivot strategy comparison
        // =========================

        System.out.println("QuickSort Pivot Comparison (ns):");

        System.out.printf("  %-20s : %.2f ns%n",
                "Last Pivot",
                lastTimeNs);

        System.out.printf("  %-20s : %.2f ns%n",
                "Middle Pivot",
                middleTimeNs);

        System.out.println();

        // =========================
        // Generate sorted result
        // =========================

        List<Location> sortedList =
                new ArrayList<>(originalList);

        middlePivot.sort(sortedList);

        List<Location> top10 =
                getTop10(sortedList);

        // =========================
        // Output Top 10
        // =========================

        System.out.println("Top 10 Locations:");

        for (int i = 0; i < top10.size(); i++) {

            System.out.println(
                    (i + 1) + ". " + top10.get(i)
            );
        }
    }
}
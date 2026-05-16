package service;

import model.Location;
import sort.*;
import util.Timer;

import java.util.ArrayList;
import java.util.List;

public class SortingService {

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

        // Baselines
        double bubbleTime =
                Timer.measureAverageRuntime(bubbleSort, originalList, 5);

        double mergeTime =
                Timer.measureAverageRuntime(mergeSort, originalList, 5);

        // Pivot comparison (core experiment)
        double lastTime =
                Timer.measureAverageRuntime(lastPivot, originalList, 5);

        double middleTime =
                Timer.measureAverageRuntime(middlePivot, originalList, 5);

        // Print baseline first (optional but clean)
        System.out.printf("%-25s : %.2f ns%n",
                bubbleSort.getAlgorithmName(), bubbleTime);

        System.out.printf("%-25s : %.2f ns%n",
                mergeSort.getAlgorithmName(), mergeTime);

        System.out.println();

        // Pivot comparison (MAIN RESULT)
        System.out.println("QuickSort Pivot Comparison:");
        System.out.printf("  %-20s : %.2f ns%n",
                "Last Pivot", lastTime);

        System.out.printf("  %-20s : %.2f ns%n",
                "Middle Pivot", middleTime);

        System.out.println();

        // Only ONE top 10 output (using Middle Pivot result)
        List<Location> sortedList = new ArrayList<>(originalList);
        middlePivot.sort(sortedList);

        List<Location> top10 = getTop10(sortedList);

        System.out.println("Top 10 Locations:");
        for (int i = 0; i < top10.size(); i++) {
            System.out.println((i + 1) + ". " + top10.get(i));
        }

        System.out.println("==================================================\n");
    }
}
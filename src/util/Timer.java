package util;

import model.Location;
import sort.Sorter;

import java.util.ArrayList;
import java.util.List;

public class Timer {

    public static double measureAverageRuntime(
            Sorter sorter,
            List<Location> originalList,
            int warmupRuns,
            int benchmarkRuns) {


        // Warm-up phase
        for (int i = 0; i < warmupRuns; i++) {

            List<Location> warmupList =
                    new ArrayList<>(originalList);

            sorter.sort(warmupList);
        }

        // Benchmark phase
        long totalTime = 0;

        for (int i = 0; i < benchmarkRuns; i++) {

            List<Location> testList =
                    new ArrayList<>(originalList);

            long start = System.nanoTime();

            sorter.sort(testList);

            long end = System.nanoTime();

            totalTime += (end - start);
        }

        return (double) totalTime / benchmarkRuns;
    }
}
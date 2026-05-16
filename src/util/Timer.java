package util;

import model.Location;
import sort.Sorter;

import java.util.ArrayList;
import java.util.List;

public class Timer {

    // Warm-up + repeated testing
    public static double measureAverageRuntime(Sorter sorter,
                                               List<Location> originalList,
                                               int runs) {

        // Warm-up runs
        for (int i = 0; i < 2; i++) {

            List<Location> warmupList = new ArrayList<>(originalList);
            sorter.sort(warmupList);
        }

        long totalTime = 0;

        for (int i = 0; i < runs; i++) {

            List<Location> testList = new ArrayList<>(originalList);

            long startTime = System.nanoTime();

            sorter.sort(testList);

            long endTime = System.nanoTime();

            totalTime += (endTime - startTime);
        }

        return totalTime / (double) runs;
    }
}
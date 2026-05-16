package sort;

import model.Location;

import java.util.List;

public class BubbleSort implements Sorter {

    @Override
    public void sort(List<Location> locations) {

        int n = locations.size();

        for (int i = 0; i < n - 1; i++) {

            boolean swapped = false;

            for (int j = 0; j < n - i - 1; j++) {

                if (compare(locations.get(j), locations.get(j + 1)) > 0) {

                    Location temp = locations.get(j);
                    locations.set(j, locations.get(j + 1));
                    locations.set(j + 1, temp);

                    swapped = true;
                }
            }

            // Optimization for nearly sorted datasets
            if (!swapped) {
                break;
            }
        }
    }

    private int compare(Location a, Location b) {

        // Descending priority score
        if (a.getPriorityScore() < b.getPriorityScore()) {
            return 1;
        }

        if (a.getPriorityScore() > b.getPriorityScore()) {
            return -1;
        }

        // Ascending location ID
        return a.getLocationId().compareTo(b.getLocationId());
    }

    @Override
    public String getAlgorithmName() {
        return "Bubble Sort";
    }
}
package sort;

import model.Location;

import java.util.List;

public class QuickSortMiddlePivot implements Sorter {

    @Override
    public void sort(List<Location> locations) {
        quickSort(locations, 0, locations.size() - 1);
    }

    private void quickSort(List<Location> list, int low, int high) {

        if (low < high) {

            int pivotIndex = partition(list, low, high);

            quickSort(list, low, pivotIndex - 1);
            quickSort(list, pivotIndex + 1, high);
        }
    }

    private int partition(List<Location> list, int low, int high) {

        int middle = (low + high) / 2;

        swap(list, middle, high);

        Location pivot = list.get(high);

        int i = low - 1;

        for (int j = low; j < high; j++) {

            if (compare(list.get(j), pivot) <= 0) {
                i++;
                swap(list, i, j);
            }
        }

        swap(list, i + 1, high);
        return i + 1;
    }

    private void swap(List<Location> list, int i, int j) {
        Location temp = list.get(i);
        list.set(i, list.get(j));
        list.set(j, temp);
    }

    private int compare(Location a, Location b) {

        if (a.getPriorityScore() < b.getPriorityScore()) return 1;
        if (a.getPriorityScore() > b.getPriorityScore()) return -1;

        return a.getLocationId().compareTo(b.getLocationId());
    }

    @Override
    public String getAlgorithmName() {
        return "Quick Sort (Middle Pivot)";
    }
}
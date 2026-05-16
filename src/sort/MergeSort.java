package sort;

import model.Location;

import java.util.ArrayList;
import java.util.List;

public class MergeSort implements Sorter {

    @Override
    public void sort(List<Location> locations) {

        if (locations.size() <= 1) {
            return;
        }

        mergeSort(locations, 0, locations.size() - 1);
    }
    private void mergeSort(List<Location> list, int left, int right) {

        if (left < right) {

            int mid = (left + right) / 2;

            mergeSort(list, left, mid);
            mergeSort(list, mid + 1, right);

            merge(list, left, mid, right);
        }
    }

    private void merge(List<Location> list, int left, int mid, int right) {

        List<Location> temp = new ArrayList<>();

        int i = left;
        int j = mid + 1;

        while (i <= mid && j <= right) {

            if (compare(list.get(i), list.get(j)) <= 0) {
                temp.add(list.get(i));
                i++;
            } else {
                temp.add(list.get(j));
                j++;
            }
        }

        while (i <= mid) {
            temp.add(list.get(i));
            i++;
        }

        while (j <= right) {
            temp.add(list.get(j));
            j++;
        }

        for (int k = 0; k < temp.size(); k++) {
            list.set(left + k, temp.get(k));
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
        return "Merge Sort";
    }
}
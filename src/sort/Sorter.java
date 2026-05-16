package sort;

import model.Location;

import java.util.List;

public interface Sorter {

    void sort(List<Location> locations);

    String getAlgorithmName();
}
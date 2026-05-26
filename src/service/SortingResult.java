package service;

import model.Location;

import java.util.Collections;
import java.util.List;

// Task A result for one dataset: benchmark times + Top 10 list
public class SortingResult {

    private final double bubbleTime;
    private final double mergeTime;
    private final double lastPivotTime;
    private final double middlePivotTime;
    private final List<Location> top10;

    public SortingResult(double bubbleTime,
                         double mergeTime,
                         double lastPivotTime,
                         double middlePivotTime,
                         List<Location> top10) {

        this.bubbleTime = bubbleTime;
        this.mergeTime = mergeTime;
        this.lastPivotTime = lastPivotTime;
        this.middlePivotTime = middlePivotTime;
        this.top10 = List.copyOf(top10);
    }

    public double getBubbleTime() {
        return bubbleTime;
    }

    public double getMergeTime() {
        return mergeTime;
    }

    public double getLastPivotTime() {
        return lastPivotTime;
    }

    public double getMiddlePivotTime() {
        return middlePivotTime;
    }

    // Top 10 from this dataset, used by Task B
    public List<Location> getTop10() {
        return Collections.unmodifiableList(top10);
    }
}

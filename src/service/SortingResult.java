package service;

import model.Location;

import java.util.List;

public class SortingResult {

    private double bubbleTime;
    private double quickTime;
    private double mergeTime;

    private List<Location> top10;

    public SortingResult(double bubbleTime,
                         double quickTime,
                         double mergeTime,
                         List<Location> top10) {

        this.bubbleTime = bubbleTime;
        this.quickTime = quickTime;
        this.mergeTime = mergeTime;
        this.top10 = top10;
    }

    public double getBubbleTime() {
        return bubbleTime;
    }

    public double getQuickTime() {
        return quickTime;
    }

    public double getMergeTime() {
        return mergeTime;
    }

    public List<Location> getTop10() {
        return top10;
    }
}
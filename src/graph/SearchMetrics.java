package graph;

/** Optional counters populated by shortest-path implementations for benchmarking. */
public final class SearchMetrics {

    /** Edge relax comparisons / attempts where d(u)+w evaluated. */
    public int relaxAttempts;

    /** Binary-heap extracts. */
    public int priorityQueuePolls;

    /** heap insertions including decrease-key emulation via duplicate entries. */
    public int heapInsertions;

    /** Wall-clock nano time for algorithm body (excluding result reconstruction). Can be filled by caller. */
    public long elapsedNanosAlgorithm;
}

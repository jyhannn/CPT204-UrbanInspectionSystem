# CPT204 Urban Inspection System

Coursework project for **CPT204**: candidate ranking (Task A) and weighted shortest-path routing on a road network (Task B), with optional terminal benchmarks and query modes.

## Requirements

- **JDK 17+**
- No external build tools — compile with `javac`
- GUI mode (`--query`) needs a desktop JVM (not headless)

## Build

From the project root:

```bash
javac -d out $(find src -name "*.java")
```

Compiled classes go to `out/`.

## Run (default)

Runs **Task A** (sorting on three candidate CSVs) then **Task B** (four fixed shortest-path cases):

```bash
java -cp out Main
```

Location IDs must exist in `data/paths.csv`. Waypoints use commas, semicolons, or new lines; visit order is left-to-right.

---

## Terminal flags (all runnable from the command line)

| Flag | What it does |
|------|----------------|
| *(none)* | Task A + Task B Cases 1–4 only |
| `--bench` | After Case 2, compare **Dijkstra** vs **bidirectional Dijkstra** (timing + heap stats) |
| `--unit-weight-compare` | After Task B, compare **BFS (hop count)** vs **Dijkstra on w=1 graph** (Case 2 endpoints) |
| `--console-query` | Interactive terminal routing: `From` / `To` / optional `Via` (empty `From` to quit) |
| `--query` | Open Swing window for the same routing |

Flags can be combined in any order.

### Examples

```bash
# Task A + Task B only
java -cp out Main

# Task B + algorithm benchmark (Case 2: A1 → A10)
java -cp out Main --bench

# Task B + unweighted BFS vs Dijkstra experiment
java -cp out Main --unit-weight-compare

# Both benchmarks in one run
java -cp out Main --bench --unit-weight-compare

# Task B + terminal query loop
java -cp out Main --console-query

# Everything except GUI
java -cp out Main --bench --unit-weight-compare --console-query
```

---

## What each run prints

### Task A (always)

For each of `candidates_A/B/C.csv`:

- Bubble Sort / Merge Sort average time (ns)
- QuickSort last-pivot vs middle-pivot comparison (ns)
- **Top 10** locations by priority score

### Task B (always)

Four cases using top-10 nodes from sorted datasets (e.g. `L0001`, `L0010`, …):

| Case | Query |
|------|--------|
| 1 | A1 → itself |
| 2 | A1 → A10 (direct) |
| 3 | A1 → B1 via B5 |
| 4 | A1 → C1 via B5 then C5 |

Each case prints: start, destination, full path, **total cost**.

Implementation: `WeightedGraph.shortestPathBetween()` per segment; waypoints chained in `GraphService`.

### `--bench` output

Runs after Case 2, on the **same endpoints** as Case 2 (A1 → A10):

```
--- Extended benchmark (Case 2 weighted routing) ---
  Dijkstra (baseline)            avg   XXX.XXX μs | heap push XXXX.X poll XXXX.XX relax XXXX.X
  Bidirectional Dijkstra         avg   XXX.XXX μs | heap push  XXX.X poll   XX.XX relax  XXX.X
  Weighted shortest distance reference = 27.000000
```

- **12 warmup** + **40 timed** runs per algorithm
- `heap push` = priority-queue insertions, `poll` = extractions, `relax` = edge relax attempts
- Reference cost should match Case 2 total cost

### `--unit-weight-compare` output

Builds a copy of the road graph with **every edge weight = 1.0**, then routes Case 2 endpoints:

```
--- BFS hops vs Dijkstra on w=1 graph ---
(A) BFS: path + hop count
(B) Dijkstra on w=1 copy: path + edge count (should match BFS)
(C) Mean time μs + enqueue/dequeue/relax counts (12 warmup, 40 timed runs)
```

Uses `UnweightedGraph.shortestPathByHopCount()` vs `WeightedGraph.shortestPathBetween()` on the unit-weight copy.

### `--console-query`

After Task B (and any benchmarks), prompts:

```
From: L0001
To:   L0010
Via:  L0105
```

Prints shortest path and cost, or an error if IDs are missing from the graph.

---

## Data

| File | Role |
|------|------|
| `data/candidates_A.csv` | Dataset A — `location_id`, `priority_score` |
| `data/candidates_B.csv` | Dataset B |
| `data/candidates_C.csv` | Dataset C |
| `data/paths.csv` | Undirected edges: `from_location`, `to_location`, `weight` |

Graph stores **topology + weights only** (no coordinates).

---

## Project layout

```
src/
  Main.java              Entry point, CLI flags
  model/                 Location, Edge, WeightedEdge
  graph/                 Graph interface, UnweightedGraph, WeightedGraph, results
  sort/                  Sorter interface + sorting algorithms (Task A)
  service/               GraphService, SortingService
  ui/                    PathQueryFrame (Swing)
  util/                  CSVReader, PathQueryTokens, Timer
data/                    CSV inputs
```

### Graph classes

```
Graph<V>
  └── UnweightedGraph<V>     vertices + adjacency list, dfs/bfs
        └── WeightedGraph<V> weighted edges, Dijkstra, bidirectional search
```

Main methods:

- `shortestPathBetween(from, to)` — Task B routing
- `getShortestPath(sourceIndex)` — single-source Dijkstra, returns `ShortestPathTree`
- `shortestPathByHopCount(start, goal)` — BFS hop count (`--unit-weight-compare`)
- `bidirectionalShortestPath(start, goal)` — `--bench`

# CPT204 Urban Inspection System

Coursework project for **CPT204**: candidate ranking (Task A) and weighted shortest-path routing on a road network (Task B), with an optional interactive query interface.

## Requirements

- **JDK 17+** (or any JDK with standard library support for `java.util` and Swing)
- No external build tools — compile with `javac`

## Build

From the project root:

```bash
javac -d out $(find src -name "*.java")
```

Compiled classes go to `out/`.

## Run

Default run executes **Task A** (sorting experiments on three candidate datasets) and **Task B** (four fixed shortest-path cases using Dijkstra):

```bash
java -cp out Main
```

### Optional flags

| Flag | Description |
|------|-------------|
| `--bench` | After Task B Case 2, print a timing comparison: Dijkstra vs bidirectional Dijkstra (mean μs, heap push/poll/relax). |
| `--console-query` | Interactive terminal route lookup after Task B. Prompts for `From`, `To`, and optional `Via` stops. Leave `From` empty to quit. |
| `--query` | Open a Swing window (`PathQueryFrame`) for the same weighted routing with optional waypoints. |
| `--unit-weight-compare` | Compare hop-count BFS vs Dijkstra on an in-memory copy of the graph where every edge weight is `1.0` (Case 2 endpoints). |

Examples:

```bash
java -cp out Main --bench
java -cp out Main --console-query
java -cp out Main --query
java -cp out Main --bench --console-query
```

Location IDs must exist in `data/paths.csv`. Waypoints can be separated by commas, semicolons, or new lines; visit order is fixed left-to-right.

## Data

| File | Role |
|------|------|
| `data/candidates_A.csv` | Candidate locations for Dataset A |
| `data/candidates_B.csv` | Candidate locations for Dataset B |
| `data/candidates_C.csv` | Candidate locations for Dataset C |
| `data/paths.csv` | Undirected road edges (`from_location`, `to_location`, `weight`) |

The graph has **topology and edge weights only** — no geographic coordinates. Routing optimality is defined by summed CSV weights.

## Project layout

```
src/
  Main.java                 Entry point, CLI flags, console query loop
  graph/                    Graph, Dijkstra, bidirectional Dijkstra, BFS, path results
  sort/                     Sorting algorithms (Task A)
  service/                  GraphService (Task B cases, waypoint routing), SortingService
  ui/                       Swing query frame
  util/                     CSV I/O, waypoint parsing/validation, timing helpers
  model/                    Location, Edge
data/                       CSV inputs
```

## Task B routing (summary)

- **Cases 1–4**: Printed automatically — self-path, A1→A10, A1→B1 via B5, A1→C1 via B5 then C5 (nodes chosen from top-10 sorted candidates per dataset).
- **Waypoint queries**: `GraphService.shortestPathViaWaypoints` chains Dijkstra legs along `start → w₁ → … → wₖ → goal`.
- **Primary algorithm**: Dijkstra on non-negative weights. Bidirectional Dijkstra is used only for `--bench` comparison.

GUI modes require a desktop JVM (not headless).

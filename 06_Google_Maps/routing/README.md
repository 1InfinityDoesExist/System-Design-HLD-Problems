# Google Maps (Routing) — core mechanism demo

A runnable, single-`main()` trace of the interview's heart: modelling roads as a **time-weighted
directed graph** and walking the routing ladder **Dijkstra → A\***, then folding in **live traffic**
(the CRP idea) to reroute.

## What each class does

- **`Node`** — an intersection with planar coordinates (km) and a straight-line `distanceKmTo` used
  by the A* heuristic.
- **`Edge`** — a directed road segment. Its weight is **travel time** (`distanceKm / speed × 60`),
  not distance — the mistake juniors make. `setSpeedKmph` lets live traffic reweight it.
- **`RoadGraph`** — adjacency lists of edges. `addRoad` adds a bidirectional pair; `addOneWay`
  models one-way streets; `congest` drops a segment's speed to simulate a jam.
- **`Router`** — the two algorithm kernels (imperative on purpose — this is the DSA core):
  - **`dijkstra`** — a `PriorityQueue` ordered by tentative cost, relaxing edges and settling the
    cheapest node each step. Correct, but it explores in **all** directions.
  - **`astar`** — the same relaxation, but the frontier is ordered by `g + h`, where the heuristic
    `h(v) = straightLine(v, target) / maxSpeed × 60` is an **admissible** lower bound on remaining
    time (no edge is faster than `maxSpeed`, so it never overestimates). The heuristic pulls the
    search into a cone toward the goal, so it settles far fewer nodes for the **same** optimal path.
  - Both report `nodesSettled`, which is the whole point of the comparison.
- **`PathResult`** — the reconstructed path, its total minutes, and the node-settle count.

## What the demo prints

1. **Dijkstra vs A\*** — on a 4×4 city grid (40 km/h) crossed by a diagonal highway (100 km/h),
   both find the same fastest route `n00 → n11 → n22 → n33` (~5.09 min), but A* settles about **half**
   the nodes Dijkstra does — the guided-search win.
2. **Live-traffic reroute** — a jam slows the `n11–n22` highway segment; re-running A* **reroutes**
   around it via a city detour (`n00 → n11 → n21 → n22 → n33`, ~9.39 min). The graph **topology never
   changed** — only an edge weight moved — which is exactly the CRP answer to "doesn't traffic
   invalidate your precomputation?".

## Run it

```bash
mvn -q -o compile          # or: mvn -q compile   (first run, online)
java -cp routing/target/classes \
  com.codivora.education.hldp.maps.MapsDemo
```

The program prints its trace and exits.

## Trade-offs covered (from the PDF)

- **Edge weight = time, not distance** (varies with speed / traffic).
- The **ladder**: Dijkstra (correct, slow) → A* (guided by an admissible heuristic) → (named next
  step) Contraction Hierarchies / CRP for millisecond continent-scale queries.
- **Topology vs metric split**: live traffic touches only edge weights (the cheap "metric"), so
  routes adapt without rebuilding graph structure.
- A* is the interactive fallback; CH/CRP is what production uses at planet scale.

# Google Maps (Routing) — Spring Boot examples

Runnable demo of the core mechanism behind "Design Google Maps": the routing engine.

- **`routing/`** — a plain-Java `main()` that models roads as a time-weighted directed graph and
  runs the routing ladder: Dijkstra and A* (with an admissible straight-line-time heuristic) finding
  the same optimal path while A* settles far fewer nodes, then a live-traffic edge reweight that
  reroutes around a jam (the topology-vs-metric / CRP idea).

## Build & run

```bash
mvn -q -o compile
java -cp routing/target/classes \
  com.codivora.education.hldp.maps.MapsDemo
```

Aggregator POM: `packaging=pom`, parent `spring-boot-starter-parent:3.5.16`, Java 21, groupId
`com.codivora.education`.

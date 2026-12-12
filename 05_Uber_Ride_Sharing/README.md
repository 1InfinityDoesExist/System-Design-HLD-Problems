# Uber (Ride-Sharing) — Spring Boot examples

Runnable demo of the core mechanism behind "Design Uber".

- **`ridesharing/`** — a plain-Java `main()` that traces the geospatial index (geohash + grid cells,
  O(1) re-bucketing, cell-and-8-neighbor nearest search), race-free dispatch via an atomic
  compare-and-set claim (six riders, one winner), and surge pricing from a per-cell demand/supply
  ratio smoothed across neighbors with BigDecimal fares.

## Build & run

```bash
mvn -q -o compile
java -cp ridesharing/target/classes \
  com.codivora.education.hldp.ridesharing.RideSharingDemo
```

Aggregator POM: `packaging=pom`, parent `spring-boot-starter-parent:3.5.16`, Java 21, groupId
`com.codivora.education`.

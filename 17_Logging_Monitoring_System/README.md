# Logging & Monitoring — Spring Boot Examples

The write-bound core of an observability pipeline, as a runnable plain-Java demo.

## Modules

- `logging-monitoring` — a **bounded ingest buffer** that absorbs a 100x spike and sheds explicitly,
  **metric aggregation** (counter + bucketed **histogram** with p50/p95/p99 by interpolation), and a
  **threshold alert** with a **for-duration** state machine. `main()` prints the trace.

## Build

```
mvn -q -o compile
```

Then run the demo:

```
java -cp logging-monitoring/target/classes com.codivora.education.hldp.logging.LoggingDemo
```

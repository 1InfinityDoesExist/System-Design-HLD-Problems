# Distributed Task Scheduler — Spring Boot Examples

The correctness core of a distributed scheduler, as a runnable plain-Java demo.

## Modules

- `task-scheduler` — a **due-time priority queue** with atomic claims, **lease + heartbeat + reaper**
  (at-least-once), **retry with exponential backoff + dead-letter**, **dedup** for exactly-once
  effect, and **cron re-arm**. `main()` prints the trace over a logical clock.

## Build

```
mvn -q -o compile
```

Then run the demo:

```
java -cp task-scheduler/target/classes com.codivora.education.hldp.scheduler.SchedulerDemo
```

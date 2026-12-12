# Distributed Rate Limiter — Spring Boot examples

Runnable demo of the core mechanism behind "Design a Distributed Rate Limiter".

- **`ratelimiter/`** — a plain-Java `main()` that walks the algorithm ladder (fixed window →
  sliding-window log → sliding-window counter → token bucket), naming each flaw: the fixed-window
  boundary burst, the sliding-log memory cost, the counter's weighted-blend fix, and the token
  bucket's lazy refill with a burst cap. A final scene proves thread-safety — 8 threads on one bucket
  never exceed capacity (the atomic-critical-section stand-in for a Redis Lua script). Uses an
  injected manual clock so refills and window boundaries are exact and reproducible.

## Build & run

```bash
mvn -q -o compile
java -cp ratelimiter/target/classes \
  com.codivora.education.hldp.ratelimiter.RateLimiterDemo
```

Aggregator POM: `packaging=pom`, parent `spring-boot-starter-parent:3.5.16`, Java 21, groupId
`com.codivora.education`.

# News Feed (Twitter / Instagram) — Spring Boot examples

Runnable demo of the core mechanism behind "Design a News Feed".

- **`feed/`** — a plain-Java `main()` that traces the defining decision: fan-out on write (push) vs
  fan-out on read (pull), the celebrity hybrid that flags high-follower authors and pulls them at
  read time, and a heap-based k-way timeline merge that interleaves the pushed feed with celebrity
  pulls by time. Also shows delete-by-tombstone at hydration and cache-miss rebuild-by-pull.

## Build & run

```bash
mvn -q -o compile
java -cp feed/target/classes \
  com.codivora.education.hldp.feed.FeedDemo
```

Aggregator POM: `packaging=pom`, parent `spring-boot-starter-parent:3.5.16`, Java 21, groupId
`com.codivora.education`.

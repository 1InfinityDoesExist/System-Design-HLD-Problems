# Notification System — Spring Boot examples

Runnable demo of the core mechanism behind "Design a Notification System".

- **`notification/`** — a plain-Java `main()` that traces the multi-channel pipeline: Strategy/adapter
  providers behind one interface with a registry (add a channel with zero worker changes), 3-layer
  dedup (deterministic idempotency key + mark-before-send), priority lanes (an OTP cuts ahead of a
  marketing blast), retry with exponential backoff + failure classification + dead-letter queue, and
  per-user rate limiting that transactional sends bypass.

## Build & run

```bash
mvn -q -o compile
java -cp notification/target/classes \
  com.codivora.education.hldp.notification.NotificationDemo
```

Aggregator POM: `packaging=pom`, parent `spring-boot-starter-parent:3.5.16`, Java 21, groupId
`com.codivora.education`.

# WhatsApp Messaging — Spring Boot examples

Runnable demo of the core mechanism behind "Design WhatsApp (Messaging)".

- **`messaging/`** — a plain-Java `main()` that traces the interview-critical pieces: persist-then-ack
  durability, the sent/delivered/read receipt state machine, online-vs-offline routing via a session
  registry, checkpoint-diff offline sync, group fan-out on write with partial delivery, and
  at-least-once delivery made exactly-once by message-UUID dedup.

## Build & run

```bash
mvn -q -o compile
java -cp messaging/target/classes \
  com.codivora.education.hldp.messaging.MessagingDemo
```

Aggregator POM: `packaging=pom`, parent `spring-boot-starter-parent:3.5.16`, Java 21, groupId
`com.codivora.education`.

# Distributed Key-Value Store (Dynamo) — Spring Boot examples

Runnable demo of the core mechanism behind "Design a Distributed Key-Value Store (Dynamo)".

- **`kvstore/`** — a plain-Java `main()` that traces the Dynamo essentials: a consistent-hashing ring
  with virtual nodes and preference lists, ~1/N rebalancing when a node joins (vs ~all keys for
  hash%N), leaderless get/put with N/W/R quorums (W+R>N overlap for fresh reads, W+R<=N for eventual),
  read repair, and sloppy quorum + hinted handoff to stay writable through an outage.

## Build & run

```bash
mvn -q -o compile
java -cp kvstore/target/classes \
  com.codivora.education.hldp.kvstore.KeyValueStoreDemo
```

Aggregator POM: `packaging=pom`, parent `spring-boot-starter-parent:3.5.16`, Java 21, groupId
`com.codivora.education`.

# YouTube / Netflix Streaming — Spring Boot examples

Runnable demo of the core mechanism behind "Design YouTube / Netflix".

- **`streaming/`** — a plain-Java `main()` that simulates the watch path: the chunk/manifest
  rendition ladder, client-driven adaptive bitrate (ABR) reacting to a swinging network trace with
  buffer-aware up/down switching and rebuffering, and CDN edge/shield/origin fetch with request
  coalescing and Netflix-style push pre-warming.

## Build & run

```bash
mvn -q -o compile
java -cp streaming/target/classes \
  com.codivora.education.hldp.streaming.StreamingDemo
```

Aggregator POM: `packaging=pom`, parent `spring-boot-starter-parent:3.5.16`, Java 21, groupId
`com.codivora.education`.

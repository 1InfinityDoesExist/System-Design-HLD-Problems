# URL Shortener — Spring Boot examples

Runnable demo of the core mechanism behind "Design a URL Shortener (TinyURL / Bitly)".

- **`urlshortener/`** — a plain-Java `main()` that traces the interview-critical pieces: the base62
  id→code encoder, distributed collision-free id generation (range-leasing) with a randomization
  fix, the hash-then-truncate alternative with collision retries and idempotent dedup, the
  expand/redirect path (`302` / `404` / `410`), and the atomic custom-alias reservation that beats
  the check-then-insert race.

## Build & run

```bash
mvn -q -o compile
java -cp urlshortener/target/classes \
  com.codivora.education.hldp.urlshortener.UrlShortenerDemo
```

Aggregator POM: `packaging=pom`, parent `spring-boot-starter-parent:3.5.16`, Java 21, groupId
`com.codivora.education`.

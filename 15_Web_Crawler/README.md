# Web Crawler — Spring Boot Examples

The BFS crawl loop and its defenses, as a runnable plain-Java demo.

## Modules

- `web-crawler` — a **BFS frontier** (Mercator two-level: priority front + per-host politeness back +
  timer heap), a **Bloom filter** URL seen-set with **URL normalization**, **robots + per-host
  crawl-delay**, **content dedup**, and **spider-trap** depth/budget caps. `main()` crawls a small
  in-memory web and prints the trace over a logical clock.

## Build

```
mvn -q -o compile
```

Then run the demo:

```
java -cp web-crawler/target/classes com.codivora.education.hldp.crawler.CrawlerDemo
```

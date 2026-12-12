# Distributed Cache — Spring Boot Examples

The machinery behind a warm distributed cache, as a runnable plain-Java demo.

## Modules

- `distributed-cache` — a consistent-hash **ring** (with virtual nodes) placing keys across
  `CacheNode`s, each an O(1) **LRU**; a `DistributedCache` doing **read-through / write-through** with
  **delete-on-write** invalidation, and **selective replication** so a node's death loses only its
  slice. `main()` prints the trace.

## Build

```
mvn -q -o compile
```

Then run the demo:

```
java -cp distributed-cache/target/classes \
  com.codivora.education.hldp.distcache.DistributedCacheDemo
```

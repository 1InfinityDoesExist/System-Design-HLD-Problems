# Distributed Cache — consistent hashing, LRU, read/write-through, replication

A runnable model of a Redis/Memcached-style cache cluster whose one hard job is to **stay warm
while nodes come and go**. The demo prints a step-by-step trace of the four mechanisms the chapter
centers on.

## What each class does

- **`LruCache`** — a single node's bounded store, built the textbook way: a `HashMap` for O(1)
  lookup plus a doubly-linked list ordered most-recent → least-recent. `get`/`put` move the touched
  node to the front; when a `put` overflows capacity it evicts the tail (the least-recently-used
  key) and returns it. This is the eviction data-structure the chapter calls out ("a cache is
  bounded RAM, so eviction *is* the data structure"). The pointer surgery is kept imperative on
  purpose — that is the idiomatic, interview-correct form.
- **`CacheNode`** — one cache server: an id wrapping its own `LruCache`.
- **`ConsistentHashRing`** — nodes and keys are hashed (MD5 → 64-bit) onto one circle. `replicasFor`
  finds the first node clockwise from a key's point, then keeps walking to collect the next
  *distinct physical* nodes for replicas. Each node is placed at **200 virtual-node tokens** so the
  circle is split into many small arcs (smooth balance) instead of a few lumpy ones. Adding or
  removing a node only touches the arc between it and its neighbour → ~1/N of keys move.
- **`BackingStore`** — the database, the only source of truth; counts reads/writes so the trace can
  prove when the cache absorbed a request vs when it fell through to the DB.
- **`DistributedCache`** — ties it together:
  - `readThrough`: route to the key's replicas, serve on hit; on a miss, load from the DB and
    populate every replica.
  - `writeThrough`: write the DB, then write every replica (cache stays consistent, a touch slower).
  - `writeInvalidate`: write the DB, then **DELETE** the key from every replica. Delete-on-write
    beats update-on-write because two racing updaters can strand a stale value forever, whereas a
    delete collapses the race to a clean miss that reloads truth.

## What the demo shows (`DistributedCacheDemo`)

- **A — staying warm.** 2000 keys over 4 nodes; adding a 5th remaps only ~20% (cache stays ~80%
  warm), while naive `hash % N` would remap ~80% — a near-total cold start that miss-storms the DB.
- **B — read-through / write-through / delete-on-write**, watching DB-read counts to see the cache
  absorb reads and the invalidate force a clean reload.
- **C — LRU eviction**: touching `a` makes `b` the least-recently-used, so the next insert evicts `b`.
- **D — selective replication**: a hot key lives on 2 nodes; killing its primary lets the ring
  promote the clockwise replica, which still holds the value, so the read is served warm with **zero**
  extra DB load. Replicate hot shards only — every replica doubles RAM.

## Run

```
mvn -q -o compile
java -cp distributed-cache/target/classes \
  com.codivora.education.hldp.distcache.DistributedCacheDemo
```

Streams-first throughout (routing, populate, metrics); the only imperative loops are the LRU pointer
kernel and the clockwise ring walk (a walk-with-early-stop). Zero comments.

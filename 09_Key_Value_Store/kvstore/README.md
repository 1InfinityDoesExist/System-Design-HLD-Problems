# Distributed Key-Value Store (Dynamo) — core mechanism demo

A runnable, single-`main()` trace of the Dynamo mechanisms interviewers assemble: **consistent hashing
+ virtual nodes** (placement), **N/W/R quorums** (tunable consistency), **read repair**, **eventual
consistency**, and **sloppy quorum + hinted handoff** — all over a leaderless `get`/`put`.

## What each class does

- **`Hashing`** — an MD5-based `hash(String) -> long` so keys and virtual nodes land on a large ring.
- **`ConsistentHashRing`** — a `TreeMap<Long, nodeId>` ring. Each physical node is placed at 150
  **virtual-node** points, so arcs stay even. `preferenceList(key, N)` hashes the key and walks
  **clockwise**, collecting the first `N` **distinct physical** nodes — the replicas that own the key.
  Adding a node moves only the adjacent arc (~1/N of keys), not everything.
- **`VersionedValue`** — value + a monotonic version. The coordinator bumps it on every write;
  **newest version wins** on read (a simplified stand-in for vector clocks; conflict/sibling handling
  is noted, not built).
- **`Node`** — one replica: a local key→value store, plus a **hints** map for hinted handoff. `store`
  keeps the higher version (last-write-wins by version).
- **`KeyValueStore`** (the coordinator — any node can coordinate):
  - `put` — bump version, compute the preference list, write to each healthy replica, and return
    acked once `written + hinted >= W`. If a preferred replica is **down**, it does a **sloppy
    quorum**: write to the next healthy node **with a hint** naming the intended owner (so the store
    stays writable).
  - `get` / `read` — query the first `R` healthy replicas, return the **newest version**, and
    **read-repair** any replica that answered stale by writing the winner back.
  - `recover` — bring a node back and **replay hinted writes** to it (hinted handoff).

## What the demo prints

1. **Ring placement** — a key's 3-node preference list, and 12 000 keys spread evenly across 4 nodes
   (virtual nodes at work).
2. **Rebalancing** — going from 4 to 5 nodes moves only **~20%** of keys with consistent hashing
   versus **~80%** with naive `hash % N`.
3. **N=3, W=2, R=2 (W+R>N)** — a write with one replica down still acks at quorum; a later read from
   a 2-node set that *includes* the stale replica still returns the fresh value (the write and read
   sets must **overlap**), and read-repair heals the stale one.
4. **N=3, W=1, R=1 (W+R≤N)** — faster, but a read routed to a replica that missed the write returns
   **stale** data; no overlap guarantee.
5. **Sloppy quorum + hinted handoff** — with a preferred replica down, the write lands on a fallback
   node *with a hint*; on recovery the hint is replayed and the owner catches up.

## Run it

```bash
mvn -q -o compile          # or: mvn -q compile   (first run, online)
java -cp kvstore/target/classes \
  com.codivora.education.hldp.kvstore.KeyValueStoreDemo
```

The program prints its trace and exits.

## Trade-offs covered (from the PDF)

- **Consistent hashing + vnodes**: ~1/N rebalancing, even load, failure inheritance spread across
  many nodes.
- **W+R>N is pigeonhole logic**: overlapping read/write sets guarantee a fresh read; latency tracks
  the slowest of the `W` (or `R`) acks, so smaller W/R = lower p99 but weaker freshness.
- **AP by choice**: always writable (sloppy quorum + hinted handoff), reconcile later.
- **Read repair** heals hot keys on the read path; background Merkle anti-entropy (named, not built)
  sweeps cold ones.
- **Quorum ≠ consensus**: overlap gives freshness, not a totally-ordered log.

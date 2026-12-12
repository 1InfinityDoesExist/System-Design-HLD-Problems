# Real-Time Leaderboard — the span-counting skiplist (Redis ZSET model)

The naive design (`ORDER BY score` / `COUNT(*) WHERE score > mine`) re-sorts or scans millions of
rows per query. A leaderboard is read-heavy on *ordered* data, so you pay the ordering cost **once on
write** instead of millions of times on read — which is exactly what a Redis sorted set's **skiplist +
hashmap** does. This demo builds that data structure and its operations from scratch.

## What each class does

- **`SkipList`** — the ZSET kernel: stacked linked lists where level 0 holds every member in order and
  each higher level is an express lane over ~half the nodes below (~log₂N levels). The trick the PDF
  calls out is **span counts**: every forward pointer stores how many level-0 nodes it jumps, so:
  - `rankOf` (ZREVRANK) accumulates spans down a single log-length descent — rank is **summed**, never
    scanned or counted. O(log N).
  - `topK` / `range` (ZREVRANGE) seek to a rank via spans, then walk K forward pointers.
  - `upsert` (ZADD) inserts in order in O(log N), fixing spans as it splices; a `HashMap` gives O(1)
    member→score.
  This is a DSA algorithm kernel, so it is written imperatively (that is the interview-correct form).
- **`Leaderboard`** — the facade over the skiplist:
  - **tie-break encoded into the score**: `key = points × 10¹⁰ + (10¹⁰ − timestamp)`, so points rank
    first and, on a tie, the **earlier** submission wins deterministically — no second index needed.
  - `recordAbsolute` is **max-wins** (a lower high-score is ignored); `recordDelta` is additive and
    **idempotent** by `matchId` (a retried match result can't double-count).
  - `rankOf`, `topK`, `aroundMe` (exact rank ± a neighbor window, depth-independent).

## What the demo shows (`LeaderboardDemo`)

- **A** — updates then top-5, order maintained on write.
- **B** — Erin's exact rank, an around-me window, an unranked player returning empty, and the small
  number of skiplist levels.
- **C** — Carol and Frank both scored 9200; Carol (earlier) ranks above Frank.
- **D** — an absolute 6000 is ignored (max-wins keeps 7000); a delta adds; ties at 9500 stay ordered.
- **E** — a retried `matchId` is a no-op.
- **F** — 100,000 members in 16 skiplist levels; a mid-board rank is found by a ~17-hop span-walk.

## Run

```
mvn -q -o compile
java -cp leaderboard/target/classes com.codivora.education.hldp.leaderboard.LeaderboardDemo
```

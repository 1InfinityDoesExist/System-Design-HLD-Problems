# News Feed (Twitter / Instagram) — core mechanism demo

A runnable, single-`main()` trace of the marquee decision in "Design a News Feed": **fan-out on write
(push) vs fan-out on read (pull)**, the **celebrity hybrid**, and the **k-way timeline merge** that
blends a pre-computed feed with live celebrity pulls — plus delete-by-tombstone and cache-miss
rebuild.

## What each class does

- **`Post`** — an immutable record with a time-sortable `score` (a Snowflake stand-in; higher =
  newer) and a `deleted` tombstone flag. `tombstone()` returns a deleted copy.
- **`SocialGraph`** — the two adjacency lists the design denormalizes: `followers` (author → who
  receives the post, drives fan-out) and `followees` (user → whom they read, drives pull).
  `isCelebrity(author)` is a simple follower-count threshold — the flag that flips push to pull.
- **`PostStore`** — the source of truth. Posts by id, plus an **author index** (author →
  time-ordered post ids) that serves the celebrity **pull scan**. `hydrate` turns ids into bodies
  and **drops tombstoned posts**, so a delete resolves everywhere at read with no cache rewrite.
- **`TimelineCache`** — the per-user push feed (`feed:{userId}`), a capped deque of **post ids only**
  (never bodies), newest-first. `push` prepends and trims to the cap; `page` returns a page; `evict`
  simulates Redis loss.
- **`TimelineMerger`** — the algorithm kernel: a **heap-based k-way merge** of several already-sorted
  post lists into one global-newest-first page. The `PriorityQueue` holds a cursor `{sourceIndex,
  position}` per source and repeatedly pops the highest-scoring head. This is the interview-correct
  "merge k sorted lists", kept as an imperative loop on purpose.
- **`FeedService`** — the orchestrator:
  - `publish` — store the post, then **decide push vs skip**: a normal author is fanned out on write
    (id pushed into every follower's cache); a **celebrity is skipped** (pulled later). This is the
    hybrid.
  - `readFeed` — the sub-200ms read: one cache read for the pushed page **∪** a pull of each
    celebrity followee's recent posts, then `TimelineMerger.merge` → hydrate. A cold cache falls back
    to `rebuildByPull`.
  - `rebuildByPull` — the pure fan-out-on-read path (scatter over all followees + merge); it doubles
    as the cache-miss fallback, proving the feed cache is **rebuildable state, not truth**.

## What the demo prints

1. **Fan-out on write** — Alice's posts are pushed into her followers' caches; Bob's read is one
   cache lookup.
2. **Celebrity hybrid + k-way merge** — `celeb` crosses the follower threshold and is flagged, so
   his posts are *not* fanned out; Bob's read merges his pushed Alice posts with pulled celeb posts,
   and the output is correctly interleaved by `score` (push and pull rows alternate by time).
3. **Delete propagation** — a deleted post's id still sits in the cache but drops at hydration, so it
   vanishes from the feed with no cache surgery.
4. **Cache-miss rebuild** — evicting Bob's cache forces the pure-pull path, which regenerates the
   same feed.

## Run it

```bash
mvn -q -o compile          # or: mvn -q compile   (first run, online)
java -cp feed/target/classes \
  com.codivora.education.hldp.feed.FeedDemo
```

The program prints its trace and exits.

## Trade-offs covered (from the PDF)

- **Push** = O(1) reads, O(followers) writes; **pull** = O(1) writes, O(followees) reads; the 50:1
  read skew makes push the base, and celebrities force the **hybrid**.
- **IDs, not bodies**, in caches → one source of truth; deletes/edits resolve at hydration.
- **Eventual consistency** for the feed (async fan-out), never lost (durable post store).
- The feed cache is **disposable** — a miss rebuilds by pull.
- Write hot-spot (celebrity fan-out storm) vs read hot-spot (a viral post) are two different beasts
  with two different fixes.

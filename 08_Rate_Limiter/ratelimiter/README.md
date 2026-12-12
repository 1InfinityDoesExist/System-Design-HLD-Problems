# Distributed Rate Limiter — core mechanism demo

A runnable, single-`main()` trace of the algorithm ladder the interview walks — **fixed window →
sliding-window log → sliding-window counter → token bucket** — each with its signature flaw named,
plus a **thread-safety** proof that stands in for the atomic Redis Lua script.

Time is driven by a `ManualClock` so refill and window boundaries are exact and reproducible (no
`Thread.sleep`).

## What each class does

- **`Clock` / `ManualClock`** — an injectable time source. Anchoring time to one clock is the whole
  point of "use `redis.call(TIME)` in the script" — every node agrees on `now`.
- **`RateLimiter`** — one method, `allow(clientId)`. All limiters are **per-client** (keyed maps) and
  **thread-safe** (each client's state is its own critical section).
- **`FixedWindowLimiter`** — one counter per `(client, windowId=now/W)`. O(1), but exhibits the
  **boundary burst**: 5 at the end of one window + 5 at the start of the next = 10 in a blink, each
  window individually legal.
- **`SlidingWindowLogLimiter`** — a sorted deque of timestamps; evict everything older than `now − W`,
  allow if fewer than `limit` remain. **Exact** (no boundary burst) but **O(requests)** memory per
  active client.
- **`SlidingWindowCounterLimiter`** — the production favorite. Two counters (prev, curr) and the
  blend `est = prev × (W − elapsed)/W + curr`. **Near-exact at O(1)** memory — it blocks the boundary
  burst and eases as the window slides.
- **`TokenBucketLimiter`** — the industry default. Per client, just `{tokens, lastRefillMillis}`.
  **Lazy refill**: `tokens = min(B, tokens + elapsed × rate)` computed on read (no background timers),
  then spend 1. Burst cap `B` and sustained rate `r` are tuned independently. The `synchronized`
  `tryConsume` is the read-refill-decrement **critical section** — exactly what the atomic Lua script
  guarantees in a real Redis limiter.

## What the demo prints

1. **Fixed window** — 10 requests slip across the `900ms → 1000ms` boundary (2× the intended rate).
2. **Sliding window counter** — the same burst is blocked at the boundary (`0` allowed at `t=1000`)
   and gradually re-allowed as the window slides.
3. **Token bucket** — a burst of 5 fires at once, 5 more after a 1s refill, and only a partial 1
   after a 200ms refill.
4. **Sliding window log** — exact: the 5 requests at `t=900` still count at `t=1000` (so `0`
   allowed), then 5 more once they age out — no boundary burst, at O(n) memory cost.
5. **Thread-safety** — 8 threads fire 50 requests each (400 total) at one 100-token bucket with a
   frozen clock; **exactly 100** are allowed, never more.

## Run it

```bash
mvn -q -o compile          # or: mvn -q compile   (first run, online)
java -cp ratelimiter/target/classes \
  com.codivora.education.hldp.ratelimiter.RateLimiterDemo
```

The program prints its trace and exits.

## Trade-offs covered (from the PDF)

- **Accuracy vs memory**: fixed (O(1), boundary burst) → log (exact, O(n)) → counter (near-exact,
  O(1)).
- **Bursts**: token bucket allows controlled bursts (`B`) while capping the sustained rate (`r`).
- **Atomicity**: read-refill-decrement must be one indivisible unit or two threads spend the last
  token — here a per-bucket `synchronized` block, in production a single-threaded Redis Lua script.
- **Distributed notes** (named, not built): shared Redis + `EXPIRE` to bound memory, one server-side
  clock, fail-open vs fail-closed when the store is down.

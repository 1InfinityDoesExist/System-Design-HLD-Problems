# Logging & Monitoring — ingest buffer, metric aggregation, alerting

Observability infrastructure has a cruel constraint: its load peaks exactly when everything else is
failing (errors explode log volume 100×), and that is the moment it must not fall over. This demo
models the three load-bearing mechanisms: a **bounded ingest buffer**, **metric aggregation** into
percentiles, and **threshold alerting** that pages on sustained pain, not blips.

## What each class does

- **`BoundedBuffer`** — the agent/Kafka shock absorber. `offer` accepts an event or, when full,
  **drops it and counts the drop** — so a producer never blocks and a slow indexer can never wedge the
  host it is meant to protect. `drainUpTo` lets the consumer drain at its own safe pace. The senior
  move the chapter stresses: loss under overload is **explicit and measured**, never silent.
- **`Counter`** — a monotonic count (requests, errors) — the cheapest metric.
- **`Histogram`** — the aggregation kernel: fixed latency **buckets** (`≤5, ≤10, … ≤1000` ms, plus
  `+Inf`); `observe` files a sample into its bucket and tracks count + sum. `quantile(q)` computes
  **p50/p95/p99** by walking the cumulative bucket counts to the target rank and **linearly
  interpolating** within the containing bucket — exactly how Prometheus' `histogram_quantile` works,
  so percentiles cost O(buckets), not a sort of every sample.
- **`AlertRule`** — a threshold with a **for-duration** state machine
  (`INACTIVE → PENDING → FIRING`): a breach must hold for N consecutive evaluations before it pages.
  A single spike enters `PENDING` and clears without paging; only a sustained breach reaches `FIRING`.
  This is the machinery that kills blip-spam and alert fatigue.

## What the demo shows (`LoggingDemo`)

- **A** — steady load drains cleanly; a 500-event spike against a 100-slot buffer draining 50/tick
  sheds 850 events **explicitly** while the buffer depth stays visible ("behind but not blind").
- **B** — 1000 requests aggregated: a request counter, a slow-request counter, and
  `p50 ≈ 42ms / p95 ≈ 230ms / p99 ≈ 500ms` from bucket interpolation.
- **C** — a `p99 > 500ms for 3 ticks` rule ignores the single blip at tick 2 and pages only when the
  breach is sustained at tick 6.

Streams-first (aggregation, bucket selection, per-tick simulation); the only imperative loops are the
quantile cumulative walk and the buffer drain (genuine multi-variable / early-exit kernels). Zero
comments.

## Run

```
mvn -q -o compile
java -cp logging-monitoring/target/classes com.codivora.education.hldp.logging.LoggingDemo
```

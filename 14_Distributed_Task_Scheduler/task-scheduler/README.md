# Distributed Task Scheduler — due-time queue, leases, retries, dedup

"Cron, but distributed" is really the question: how do you get *runs once, on time, through crashes*
out of machines that can each die at any moment? This demo models the mechanisms that answer it,
driven by a `LogicalClock` so time is deterministic (no sleeping).

## What each class does

- **`Job`** — the durable job row: `nextRun`, `state`, `owner`, `leaseUntil`, `attempts`, and (for
  recurring jobs) a `periodSeconds`. Its `scheduledRunTime` is captured at claim time and forms the
  dedup key `job_id@scheduledRunTime` — the same logical firing always yields the same key.
- **`JobStore`** — the store plus the **due-index**, a `PriorityQueue` ordered by `nextRun`:
  - `claimDue` is the dispatch kernel — peek the min, pop while it is due, flip `PENDING → CLAIMED`
    with a **lease**. It is `synchronized`, modelling the atomic `SELECT … FOR UPDATE SKIP LOCKED`
    claim that lets many pollers race with exactly one winner per row.
  - `heartbeat` slides `leaseUntil` forward for a healthy long job.
  - `reapExpiredLeases` is the **visibility-timeout reaper**: a `CLAIMED` row whose lease is in the
    past (its worker crashed) flips back to `PENDING` and re-enters the due-index — the source of
    **at-least-once**.
  - `fail` bumps `attempts`, reschedules with **exponential backoff** (`base · 2^(n-1)`), and after
    `maxAttempts` diverts to the **dead-letter queue** so a poison job can't loop forever.
  - `complete` marks one-shots `DONE`; a **recurring** job **re-arms** itself (`nextRun +=
    periodSeconds`, back to `PENDING`).
- **`ExecutionLog`** — a set of executed idempotency keys; `claim` is an atomic "insert if absent",
  the dedup that turns unavoidable double-delivery into single-effect.
- **`TaskScheduler`** — the facade a worker drives: `dispatch` (claim due jobs), `deliver` (dedup-
  guarded effect), `ack` (complete/re-arm), `reportFailure`, `heartbeat`, `reap`.

## What the demo shows (`SchedulerDemo`)

- **A** — jobs dispatch only when due, earliest `nextRun` first.
- **B** — a heartbeat keeps a long job leased; when the worker crashes, the reaper reclaims it and
  another worker picks it up (nothing lost).
- **C** — a failing job retries at `t=10`, `t=30` (backoff doubles), then dead-letters on attempt 3.
- **D** — a firing delivered twice (crash before ack → reaper re-delivers) effects **exactly once**.
- **E** — a recurring job fires at `t=0`, re-arms itself to `t=60`, and fires again with a fresh
  dedup key.

Streams-first (reaper filter, id rendering, dead-letter join); the only imperative loop is the
due-time priority-queue drain (peek-min / pop-if-due) — the idiomatic kernel. Zero comments.

## Run

```
mvn -q -o compile
java -cp task-scheduler/target/classes com.codivora.education.hldp.scheduler.SchedulerDemo
```

# BookMyShow / Ticketmaster — seat holds, no double-booking, payment confirm

Ticket booking is a concurrency problem wearing a booking UI: two users tap seat F7 the same
millisecond, exactly one may get it, and if the winner's payment fails the seat must return to the
pool. This demo models the hold protocol and proves the anti-oversell guarantee with **real threads**.

## What each class does

- **`Seat` / `SeatStatus`** — a seat row and its state machine: `AVAILABLE → HELD (TTL) → BOOKED`, with
  `HELD → AVAILABLE` on expiry, cancel, or payment failure.
- **`SeatInventory`** — the booking logic, where every mutation is an **atomic compare-and-set**:
  - `claim` is the marquee mechanism — `synchronized` on the seat row (the DB row lock), it flips
    `AVAILABLE → HELD` **only if** the seat is (effectively) available, and returns a boolean that is
    the `rows_updated` answer: `true` = you won, `false` = someone beat you. No read-then-write, so
    there is no TOCTOU gap for two threads to slip through.
  - **lazy expiry** is baked into `claim`/`statusOf` (`HELD` with a past `expiresAt` counts as
    `AVAILABLE`) — the correctness floor; the **`reapExpired`** sweeper is the freshness layer that
    returns abandoned holds to the pool.
  - `confirm` (payment success) flips `HELD → BOOKED` conditionally — `WHERE status=HELD AND heldBy=U
    AND expires>now` — so a payment landing **after** the hold expired fails and takes the refund
    path; a seat is never granted without a live hold, and re-confirming is idempotent.
  - `claimAll` is the multi-seat cart: claim in canonical (sorted) order, roll back everything on any
    failure — all-or-nothing, no orphan singles, no deadlocks.

## What the demo shows (`TicketingDemo`)

- **A** — the lifecycle: Alice holds F7, Bob's claim returns `false` (`rows_updated=0`), Alice confirms
  to `BOOKED`.
- **B** — **8 real threads** race for one seat behind a start-gate; exactly **one** wins. The
  compare-and-set is the whole concurrency answer — no distributed lock needed.
- **C** — a 7s hold blocks a rival; after expiry, lazy reclaim succeeds and the reaper releases an
  abandoned hold.
- **D** — a 3-seat cart where one seat is taken rolls back cleanly (no orphan holds), then a 2-seat
  cart succeeds.
- **E** — a payment that completes **after** the hold expired is confirmed-rejected and refunded; the
  reaper returns the seat to the pool ("never charged with no seat, silently").

Streams-first (inventory setup, reaper sweep, cart ordering); the concurrency guarantee uses real
threads with per-seat synchronization; a logical clock makes TTL deterministic. Zero comments.

## Run

```
mvn -q -o compile
java -cp ticketing/target/classes com.codivora.education.hldp.ticketing.TicketingDemo
```

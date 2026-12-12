# Uber (Ride-Sharing) — core mechanism demo

A runnable, single-`main()` trace of the interview's core parts: the **geospatial index** (geohash +
grid cells), **nearest-driver matching** with a **race-free atomic claim**, and **surge pricing**
from a per-cell demand/supply ratio.

## What each class does

- **`LatLng`** — a coordinate with a real **haversine** `distanceKmTo` (great-circle km), used for the
  true-distance filter after the cell prune.
- **`Geohash`** — encodes a point into a base32 geohash by interleaving longitude/latitude bits. The
  demo shows the key property: **nearby points share a long prefix**, far points diverge early. (A
  bit-interleaving kernel, so it stays an imperative loop.)
- **`Cell` / `GeoGrid`** — the live in-memory index. `cellOf` buckets a point into a fixed grid cell.
  `update` is the **O(1) re-bucket** on a driver ping: same cell → overwrite in place; new cell →
  move the id between two sets (no DB write). `nearby` gathers the **center cell + its 8 neighbors**
  (the 3×3 block juniors forget), unions the driver ids, computes true distance, and returns the
  in-radius candidates sorted — never a scan over all drivers.
- **`DriverStatus` / `DispatchService`** — the correctness heart. Statuses live in a
  `ConcurrentHashMap`, and `offer` is `status.replace(id, AVAILABLE, OFFERED)` — an **atomic
  compare-and-set**. Two riders racing for one driver can never both win: exactly one CAS succeeds,
  the loser cascades. `match` ranks the available candidates and claims the first that the CAS lets
  it take.
- **`SurgeEngine`** — per-cell **demand/supply ratio** mapped through a curve to a multiplier, then
  **smoothed across neighbor cells** so a surge zone edge doesn't jump across one street.
- **`FareQuote`** — the fare in `BigDecimal` (base + per-km + per-minute) × the frozen multiplier.

## What the demo prints

1. **Geohash prefixes** — a near driver shares 6/7 geohash chars with the rider; a far driver shares
   only 2.
2. **Geo index** — a driver ping crosses a cell edge and is re-bucketed; the rider's 3×3 search
   returns the two in-range drivers (including the one just across the edge) and prunes the far ones
   without a distance check.
3. **Race-free dispatch** — six riders offer the same driver at once; exactly **one** CAS wins; then
   with that driver `ON_TRIP`, a new match cascades to the next nearest available driver.
4. **Surge pricing** — a hot cell (ratio 4.0) raw-surges to ×2.5, a calm neighbor stays ×1.0, the
   neighbor-smoothed multiplier lands at ×1.75, and the fares are computed and shown as frozen quotes.

## Run it

```bash
mvn -q -o compile          # or: mvn -q compile   (first run, online)
java -cp ridesharing/target/classes \
  com.codivora.education.hldp.ridesharing.RideSharingDemo
```

The program prints its trace and exits.

## Trade-offs covered (from the PDF)

- **In-memory index vs DB**: ~1.25M pings/sec survive only as O(1) set moves; the DB is never on the
  ping path (locations are eventually consistent, self-healing in one ping).
- **Cell + 8 neighbors**: cells have hard edges, so the nearest driver is often in the cell next door.
- **Atomic CAS, not a mutex**: the indivisible check-and-flip is what makes double-booking impossible.
- **Two consistency lanes**: loose/in-memory for locations, strong/transactional for money.
- **Surge = per-cell sliding-window ratio**, smoothed across (equidistant hex) neighbors, quoted then
  frozen at acceptance.

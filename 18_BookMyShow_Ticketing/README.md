# BookMyShow / Ticketmaster — Spring Boot Examples

The seat-hold concurrency core of a ticketing system, as a runnable plain-Java demo.

## Modules

- `ticketing` — a seat **state machine** (`AVAILABLE → HELD → BOOKED`) enforced by an **atomic
  compare-and-set** claim (no double-booking, proven with real threads), **TTL seat holds** with lazy
  expiry + a reaper, **multi-seat all-or-nothing** carts, and **payment confirm** with the
  payment-after-expiry refund path. `main()` prints the trace.

## Build

```
mvn -q -o compile
```

Then run the demo:

```
java -cp ticketing/target/classes com.codivora.education.hldp.ticketing.TicketingDemo
```

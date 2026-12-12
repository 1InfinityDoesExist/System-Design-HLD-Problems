package com.codivora.education.hldp.ticketing;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

public final class TicketingDemo {
  private TicketingDemo() {}

  public static void main(String[] args) throws InterruptedException, ExecutionException {
    seatLifecycle();
    concurrentRaceForOneSeat();
    ttlExpiryAndReaper();
    multiSeatAllOrNothing();
    paymentAfterExpiry();
  }

  private static SeatInventory auditorium() {
    return new SeatInventory(IntStream.rangeClosed(1, 20).mapToObj(i -> "F" + i).toList());
  }

  private static void seatLifecycle() {
    System.out.println("=== A. Seat state machine: AVAILABLE -> HELD -> BOOKED (atomic claim) ===");
    SeatInventory inv = auditorium();
    long now = 0;
    System.out.println("  F7 status = " + inv.statusOf("F7", now));
    System.out.println(
        "  Alice claim F7 -> "
            + inv.claim("F7", "Alice", now, 420)
            + "  status="
            + inv.statusOf("F7", now));
    System.out.println(
        "  Bob claim F7 (held) -> "
            + inv.claim("F7", "Bob", now, 420)
            + "  (rows_updated=0: seat taken)");
    System.out.println(
        "  Alice pays -> confirm -> "
            + inv.confirm("F7", "Alice", now)
            + "  status="
            + inv.statusOf("F7", now)
            + "\n");
  }

  private static void concurrentRaceForOneSeat() throws InterruptedException, ExecutionException {
    System.out.println("=== B. Concurrency: 8 threads grab ONE seat, exactly one may win ===");
    SeatInventory inv = auditorium();
    ExecutorService pool = Executors.newFixedThreadPool(8);
    CountDownLatch startGate = new CountDownLatch(1);
    List<Future<String>> attempts =
        IntStream.range(0, 8)
            .mapToObj(
                i ->
                    pool.submit(
                        () -> {
                          startGate.await();
                          return inv.claim("F1", "user" + i, 0, 420) ? "user" + i : null;
                        }))
            .toList();
    startGate.countDown();
    List<String> winners = new java.util.ArrayList<>();
    for (Future<String> attempt : attempts) {
      String result = attempt.get();
      if (result != null) {
        winners.add(result);
      }
    }
    pool.shutdown();
    System.out.println("  winners = " + winners.size() + " (" + winners + ")");
    System.out.println(
        "  the WHERE-clause / compare-and-set is the lock: no double-booking, no app lock\n");
  }

  private static void ttlExpiryAndReaper() {
    System.out.println(
        "=== C. Seat-hold TTL: lazy expiry + background reaper release abandoned holds ===");
    SeatInventory inv = auditorium();
    LogicalClock clock = new LogicalClock(1000);
    inv.claim("F8", "Alice", clock.now(), 7);
    System.out.println(
        "  Alice holds F8 (ttl=7s); Bob claim now -> " + inv.claim("F8", "Bob", clock.now(), 7));
    clock.advance(8);
    System.out.println(
        "  clock +8s -> F8 status (lazy) = "
            + inv.statusOf("F8", clock.now())
            + "; Bob claim -> "
            + inv.claim("F8", "Bob", clock.now(), 420)
            + " (expired hold reclaimed)");
    inv.claim("F9", "Carol", clock.now(), 7);
    clock.advance(8);
    System.out.println(
        "  Carol abandons F9; clock +8s -> reaper released "
            + inv.reapExpired(clock.now())
            + " seat(s) -> F9 = "
            + inv.statusOf("F9", clock.now())
            + "\n");
  }

  private static void multiSeatAllOrNothing() {
    System.out.println("=== D. Multi-seat cart: ordered claim, all-or-nothing rollback ===");
    SeatInventory inv = auditorium();
    long now = 0;
    inv.claim("F11", "Someone", now, 420);
    boolean cart = inv.claimAll(List.of("F10", "F11", "F12"), "Dave", now, 420);
    System.out.println("  Dave wants [F10,F11,F12] but F11 is taken -> claimAll=" + cart);
    System.out.println(
        "  rolled back: F10="
            + inv.statusOf("F10", now)
            + " F12="
            + inv.statusOf("F12", now)
            + " (no orphan singles)");
    System.out.println(
        "  Dave retries [F10,F12] -> "
            + inv.claimAll(List.of("F10", "F12"), "Dave", now, 420)
            + " (both held)\n");
  }

  private static void paymentAfterExpiry() {
    System.out.println(
        "=== E. Payment completes AFTER hold expiry -> refund path, seat NOT granted ===");
    SeatInventory inv = auditorium();
    LogicalClock clock = new LogicalClock(2000);
    inv.claim("F13", "Erin", clock.now(), 7);
    clock.advance(9);
    boolean confirmed = inv.confirm("F13", "Erin", clock.now());
    System.out.println(
        "  Erin's payment succeeds but hold expired; confirm -> "
            + confirmed
            + " (WHERE status=HELD AND expires>now fails)");
    System.out.println(
        "  -> auto-refund issued; seat NOT granted (never: charged with no seat, silently)");
    int released = inv.reapExpired(clock.now());
    System.out.println(
        "  reaper released "
            + released
            + " seat -> F13 = "
            + inv.statusOf("F13", clock.now())
            + " (back in the pool)");
  }
}

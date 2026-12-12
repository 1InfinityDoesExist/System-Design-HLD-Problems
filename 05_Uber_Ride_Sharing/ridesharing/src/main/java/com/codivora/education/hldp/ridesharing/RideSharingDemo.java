package com.codivora.education.hldp.ridesharing;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

public final class RideSharingDemo {
  private static final LatLng RIDER = new LatLng(37.7750, -122.4180);

  private RideSharingDemo() {}

  public static void main(String[] args) throws InterruptedException {
    GeoGrid grid = new GeoGrid();
    DispatchService dispatch = new DispatchService(grid);

    geohashPrefixes();
    nearestSearch(grid, dispatch);
    raceFreeDispatch(dispatch);
    surgePricing(grid, dispatch);
  }

  private static void geohashPrefixes() {
    System.out.println("=== A. Geohash: shared prefix = physically near ===");
    String rider = Geohash.encode(RIDER.lat(), RIDER.lng(), 7);
    String near = Geohash.encode(37.7751, -122.4179, 7);
    String far = Geohash.encode(37.3382, -121.8863, 7);
    System.out.println("    rider       -> " + rider);
    System.out.println(
        "    near driver -> " + near + "  (shares " + sharedPrefix(rider, near) + " chars)");
    System.out.println(
        "    far driver  -> " + far + "  (shares " + sharedPrefix(rider, far) + " chars)");
  }

  private static void nearestSearch(GeoGrid grid, DispatchService dispatch) {
    System.out.println(
        "\n=== B. In-memory geo index: O(1) re-bucket + cell-and-8-neighbor search ===");
    dispatch.register("d1", new LatLng(37.7751, -122.4179));
    dispatch.register("d2", new LatLng(37.7752, -122.4181));
    dispatch.register("d3", new LatLng(37.7500, -122.3900));
    dispatch.register("d4", new LatLng(37.7900, -122.4300));

    LatLng moved = new LatLng(37.7752, -122.4205);
    Cell before = GeoGrid.cellOf(new LatLng(37.7752, -122.4181));
    boolean rebucketed = grid.update("d2", moved);
    System.out.println(
        "    d2 ping crosses a cell edge: "
            + before
            + " -> "
            + GeoGrid.cellOf(moved)
            + " (re-bucketed="
            + rebucketed
            + ", a set move, no DB write)");

    List<Candidate> candidates = grid.nearby(RIDER, 2.0);
    System.out.println("    rider at " + GeoGrid.cellOf(RIDER) + " scans 3x3 block -> candidates:");
    candidates.forEach(
        candidate ->
            System.out.printf(
                "      %s @ %.3f km in %s%n",
                candidate.driverId(), candidate.distanceKm(), candidate.cell()));
    System.out.println("    (d3/d4 sit outside the 3x3 block -> never distance-checked)");
  }

  private static void raceFreeDispatch(DispatchService dispatch) throws InterruptedException {
    System.out.println("\n=== C. Race-free dispatch: atomic compare-and-set claim ===");
    int racers = 6;
    CountDownLatch start = new CountDownLatch(1);
    ConcurrentLinkedQueue<String> outcomes = new ConcurrentLinkedQueue<>();
    ExecutorService pool = Executors.newFixedThreadPool(racers);
    IntStream.rangeClosed(1, racers)
        .forEach(
            i ->
                pool.submit(
                    () -> {
                      await(start);
                      outcomes.add(dispatch.offer("d1") ? "WON rider-" + i : "lost rider-" + i);
                    }));
    start.countDown();
    pool.shutdown();
    pool.awaitTermination(5, TimeUnit.SECONDS);
    long winners = outcomes.stream().filter(outcome -> outcome.startsWith("WON")).count();
    System.out.println("    " + racers + " riders offered driver d1 at once -> winners=" + winners);
    System.out.println("    " + outcomes);
    dispatch.release("d1");

    dispatch.offer("d1");
    dispatch.accept("d1");
    System.out.println("    now d1 is ON_TRIP; a new rider matches -> dispatch cascades past d1:");
    dispatch
        .match(RIDER, 2.0)
        .ifPresentOrElse(
            driver -> System.out.println("      matched " + driver + " (nearest AVAILABLE)"),
            () -> System.out.println("      no driver available"));
  }

  private static void surgePricing(GeoGrid grid, DispatchService dispatch) {
    System.out.println("\n=== D. Surge pricing: per-cell demand/supply, quoted then frozen ===");
    SurgeEngine surge = new SurgeEngine();
    Cell hot = GeoGrid.cellOf(RIDER);
    Cell calm = new Cell(hot.x() + 1, hot.y());
    IntStream.range(0, 8).forEach(i -> surge.recordRequest(hot));
    surge.recordRequest(calm);
    Map<Cell, Integer> supply = Map.of(hot, 2, calm, 3);

    System.out.printf(
        "    hot %s: demand/supply ratio=%.1f -> raw surge x%s%n",
        hot, surge.ratio(hot, 2), surge.rawMultiplier(hot, 2));
    System.out.printf(
        "    calm %s: ratio=%.1f -> raw surge x%s%n",
        calm, surge.ratio(calm, 3), surge.rawMultiplier(calm, 3));
    BigDecimal smoothed = surge.smoothedMultiplier(hot, supply);
    System.out.println("    neighbor-smoothed multiplier for hot cell -> x" + smoothed);

    quote("calm ride  x1.0", FareQuote.of(5.0, 15.0, BigDecimal.ONE));
    quote("surge ride x" + smoothed, FareQuote.of(5.0, 15.0, smoothed));
    System.out.println("    the multiplier is quoted up front and frozen at acceptance (fairness)");
  }

  private static void quote(String label, FareQuote fare) {
    System.out.printf(
        "    %-18s base %s + dist %s + time %s -> total $%s%n",
        label, fare.base(), fare.distanceCharge(), fare.timeCharge(), fare.total());
  }

  private static int sharedPrefix(String a, String b) {
    return (int)
        IntStream.range(0, Math.min(a.length(), b.length()))
            .takeWhile(i -> a.charAt(i) == b.charAt(i))
            .count();
  }

  private static void await(CountDownLatch latch) {
    try {
      latch.await();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}

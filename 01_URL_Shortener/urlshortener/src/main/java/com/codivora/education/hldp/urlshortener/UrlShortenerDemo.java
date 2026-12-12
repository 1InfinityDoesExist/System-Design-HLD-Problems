package com.codivora.education.hldp.urlshortener;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

public final class UrlShortenerDemo {
  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

  private UrlShortenerDemo() {}

  public static void main(String[] args) throws InterruptedException {
    base62Math();
    counterStrategy();
    hashStrategy();
    expandLookup();
    customAliasRace();
  }

  private static void base62Math() {
    System.out.println("=== A. Base62 encoder: unique integer id -> short code ===");
    LongStream.of(0, 1, 61, 62, 125, 3521614606208L)
        .forEach(
            id -> {
              String code = Base62.encode(id);
              System.out.printf(
                  "  id=%-14d -> code=%-8s -> decode=%d%n", id, code, Base62.decode(code));
            });
    System.out.println("  62^7 = " + (long) Math.pow(62, 7) + " codes -> 7 chars last ~96 years");
  }

  private static void counterStrategy() {
    System.out.println("\n=== B. Counter + Base62 (collision-free, no existence check) ===");
    UrlStore store = new UrlStore();
    TicketServer ticketServer = new TicketServer(100_000);
    AppServer serverA = new AppServer("app-A", ticketServer);
    AppServer serverB = new AppServer("app-B", ticketServer);
    System.out.printf(
        "  range-leasing: %s owns %s, %s owns %s (coordinate once per block, not per write)%n",
        serverA.name(), serverA.currentRange(), serverB.name(), serverB.currentRange());

    ShortenStrategy raw = new CounterStrategy(serverA, store, false);
    List<String> longUrls =
        List.of("https://example.com/a", "https://example.com/b", "https://example.com/c");
    longUrls.forEach(
        url -> {
          UrlRecord record = raw.shorten(url, NOW, Duration.ofDays(365));
          System.out.printf("  %s -> %s  [%s]%n", url, record.code(), raw.name());
        });

    System.out.println("  WEAKNESS: raw ids are sequential -> codes are guessable/scrapeable:");
    System.out.println(
        "    ids 1..5 -> " + LongStream.rangeClosed(1, 5).mapToObj(Base62::encode).toList());

    System.out.println("  FIX: scramble the id first (reversible permutation) -> scattered codes:");
    System.out.println(
        "    ids 1..5 -> "
            + LongStream.rangeClosed(1, 5)
                .map(Scrambler::scramble)
                .mapToObj(Base62::encode)
                .toList());
  }

  private static void hashStrategy() {
    System.out.println(
        "\n=== C. Hash + truncate (idempotent dedup, but collisions need retries) ===");
    UrlStore store = new UrlStore();
    HashStrategy hash = new HashStrategy(store, 7);

    String url = "https://example.com/campaign/launch";
    String first = hash.shorten(url, NOW, null).code();
    String again = hash.shorten(url, NOW, null).code();
    System.out.printf("  same url twice -> %s and %s (idempotent = free dedup)%n", first, again);

    String colliding = "https://example.com/another-page";
    String naturalCode = hash.shorten(colliding, NOW, null).code();
    UrlStore forced = new UrlStore();
    forced.save(new UrlRecord(naturalCode, "https://squatter.example/occupied", NOW, null));
    HashStrategy hashOnForced = new HashStrategy(forced, 7);
    UrlRecord resolved = hashOnForced.shorten(colliding, NOW, null);
    System.out.printf(
        "  collision at '%s' (owned by another url) -> salt+rehash %d time(s) -> %s%n",
        naturalCode, hashOnForced.lastRetryCount(), resolved.code());
  }

  private static void expandLookup() {
    System.out.println("\n=== D. Expand / redirect path (302 vs 404 vs 410) ===");
    UrlStore store = new UrlStore();
    store.save(
        new UrlRecord("live1", "https://example.com/live", NOW, NOW.plus(Duration.ofDays(1))));
    store.save(
        new UrlRecord(
            "old1",
            "https://example.com/old",
            NOW.minus(Duration.ofDays(2)),
            NOW.minus(Duration.ofDays(1))));

    print("live1", store.expand("live1", NOW));
    print("ghost", store.expand("ghost", NOW));
    print("old1", store.expand("old1", NOW));
  }

  private static void customAliasRace() throws InterruptedException {
    System.out.println(
        "\n=== E. Custom alias uniqueness under concurrency (atomic putIfAbsent) ===");
    UrlStore store = new UrlStore();
    String alias = "my-launch";
    int racers = 8;
    CountDownLatch start = new CountDownLatch(1);
    ConcurrentLinkedQueue<String> outcomes = new ConcurrentLinkedQueue<>();
    ExecutorService pool = Executors.newFixedThreadPool(racers);

    IntStream.rangeClosed(1, racers)
        .forEach(
            i ->
                pool.submit(
                    () -> {
                      await(start);
                      boolean won =
                          store.save(
                              new UrlRecord(alias, "https://example.com/user/" + i, NOW, null));
                      outcomes.add(won ? "201 user-" + i : "409 user-" + i);
                    }));
    start.countDown();
    pool.shutdown();
    pool.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS);

    long winners = outcomes.stream().filter(o -> o.startsWith("201")).count();
    System.out.println("  " + racers + " threads reserved '" + alias + "' at once");
    System.out.println("  winners(201)=" + winners + " losers(409)=" + (racers - winners));
    System.out.println("  never check-then-insert: the store's atomic put is the single arbiter");
  }

  private static void print(String code, ExpandResult result) {
    System.out.println("  GET /" + code + " -> " + result.httpLine());
  }

  private static void await(CountDownLatch latch) {
    try {
      latch.await();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}

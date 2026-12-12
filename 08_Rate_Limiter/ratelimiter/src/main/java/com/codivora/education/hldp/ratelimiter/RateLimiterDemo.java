package com.codivora.education.hldp.ratelimiter;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

public final class RateLimiterDemo {
  private static final String CLIENT = "api-key-42";

  private RateLimiterDemo() {}

  public static void main(String[] args) throws InterruptedException {
    fixedWindowBoundaryBurst();
    slidingWindowCounter();
    tokenBucket();
    slidingWindowLog();
    threadSafety();
  }

  private static void fixedWindowBoundaryBurst() {
    System.out.println("=== A. Fixed window (5/sec) -> the boundary-burst flaw ===");
    ManualClock clock = new ManualClock(0);
    RateLimiter limiter = new FixedWindowLimiter(5, 1000, clock);
    int a = burst(limiter, clock, 900, 6);
    int b = burst(limiter, clock, 1000, 6);
    System.out.println(
        "    " + (a + b) + " allowed across the 900ms->1000ms boundary (2x the intended 5/sec)");
  }

  private static void slidingWindowCounter() {
    System.out.println("\n=== B. Sliding window counter (5/sec) -> closes the boundary gap ===");
    ManualClock clock = new ManualClock(0);
    RateLimiter limiter = new SlidingWindowCounterLimiter(5, 1000, clock);
    burst(limiter, clock, 900, 6);
    burst(limiter, clock, 1000, 6);
    burst(limiter, clock, 1500, 6);
    System.out.println(
        "    est = prev*weight + curr blocks the burst at the boundary, eases as the window slides");
  }

  private static void tokenBucket() {
    System.out.println("\n=== C. Token bucket (burst=5, refill=5/sec) -> lazy refill ===");
    ManualClock clock = new ManualClock(0);
    RateLimiter limiter = new TokenBucketLimiter(5, 5, clock);
    burst(limiter, clock, 0, 6);
    burst(limiter, clock, 1000, 6);
    burst(limiter, clock, 1200, 3);
    System.out.println(
        "    burst cap B fires 5 at once; refill r restores tokens over time (2 numbers per client)");
  }

  private static void slidingWindowLog() {
    System.out.println("\n=== D. Sliding window log (5/sec) -> exact but O(requests) memory ===");
    ManualClock clock = new ManualClock(0);
    RateLimiter limiter = new SlidingWindowLogLimiter(5, 1000, clock);
    burst(limiter, clock, 900, 5);
    burst(limiter, clock, 1000, 5);
    burst(limiter, clock, 1901, 5);
    System.out.println(
        "    no boundary burst (5 at t=900 still count at t=1000) -> exact, at O(n) memory cost");
  }

  private static void threadSafety() throws InterruptedException {
    System.out.println("\n=== E. Thread-safety: 8 threads x 50 hits on one bucket (cap 100) ===");
    ManualClock frozen = new ManualClock(10_000);
    RateLimiter limiter = new TokenBucketLimiter(100, 0, frozen);
    int threads = 8;
    int perThread = 50;
    AtomicInteger allowed = new AtomicInteger();
    CountDownLatch start = new CountDownLatch(1);
    ExecutorService pool = Executors.newFixedThreadPool(threads);
    IntStream.range(0, threads)
        .forEach(
            t ->
                pool.submit(
                    () -> {
                      await(start);
                      IntStream.range(0, perThread)
                          .filter(i -> limiter.allow(CLIENT))
                          .forEach(i -> allowed.incrementAndGet());
                    }));
    start.countDown();
    pool.shutdown();
    pool.awaitTermination(5, TimeUnit.SECONDS);
    System.out.println(
        "    "
            + (threads * perThread)
            + " concurrent requests -> exactly "
            + allowed.get()
            + " allowed (never over the 100 capacity)");
    System.out.println(
        "    the per-bucket critical section = the atomic Lua script in a real Redis limiter");
  }

  private static int burst(RateLimiter limiter, ManualClock clock, long atMillis, int count) {
    clock.set(atMillis);
    int allowed = (int) IntStream.range(0, count).filter(i -> limiter.allow(CLIENT)).count();
    System.out.printf(
        "    t=%4dms  fire %d -> allowed %d, denied %d%n",
        atMillis, count, allowed, count - allowed);
    return allowed;
  }

  private static void await(CountDownLatch latch) {
    try {
      latch.await();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}

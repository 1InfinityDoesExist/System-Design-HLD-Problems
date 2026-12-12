package com.codivora.education.hldp.logging;

import java.util.Random;
import java.util.stream.IntStream;

public final class LoggingDemo {
  private LoggingDemo() {}

  public static void main(String[] args) {
    ingestPipelineWithBackpressure();
    metricAggregation();
    alertThresholdWithForDuration();
  }

  private static void ingestPipelineWithBackpressure() {
    System.out.println(
        "=== A. Ingest pipeline: bounded buffer absorbs a spike, sheds explicitly ===");
    System.out.println("  (buffer capacity=100, indexer drains 50/tick; producers NEVER block)");
    BoundedBuffer<Integer> buffer = new BoundedBuffer<>(100);
    int[] arrivals = {40, 40, 500, 500, 30, 20, 10};
    System.out.println("  tick | arrived accepted dropped | bufferDepth");
    IntStream.range(0, arrivals.length)
        .forEach(
            tick -> {
              long droppedBefore = buffer.dropped();
              IntStream.range(0, arrivals[tick]).forEach(i -> buffer.offer(i));
              long droppedNow = buffer.dropped() - droppedBefore;
              buffer.drainUpTo(50);
              System.out.printf(
                  "   %d   |   %3d     %3d     %3d   |    %3d%n",
                  tick, arrivals[tick], arrivals[tick] - droppedNow, droppedNow, buffer.size());
            });
    System.out.println(
        "  total dropped = "
            + buffer.dropped()
            + "  (loss is EXPLICIT + measured during the 100x spike, never silent)\n");
  }

  private static void metricAggregation() {
    System.out.println("=== B. Metric aggregation: counter + histogram -> p50/p95/p99 ===");
    Histogram latency = new Histogram(new double[] {5, 10, 25, 50, 100, 250, 500, 1000});
    Counter requests = new Counter();
    Counter slow = new Counter();
    Random random = new Random(3);
    IntStream.range(0, 1000)
        .forEach(
            i -> {
              double ms = sampleLatency(random);
              latency.observe(ms);
              requests.increment();
              if (ms > 500) {
                slow.increment();
              }
            });
    System.out.println("  requests_total (counter)      = " + requests.value());
    System.out.printf(
        "  slow_requests (>500ms)        = %d (%.1f%%)%n",
        slow.value(), 100.0 * slow.value() / requests.value());
    System.out.printf(
        "  latency histogram: count=%d mean=%.1fms%n", latency.count(), latency.mean());
    System.out.printf(
        "  p50=%.0fms  p95=%.0fms  p99=%.0fms  (bucket-interpolated, Prometheus-style)%n%n",
        latency.quantile(0.50), latency.quantile(0.95), latency.quantile(0.99));
  }

  private static void alertThresholdWithForDuration() {
    System.out.println(
        "=== C. Alerting: page on a SUSTAINED breach, not a blip (for-duration) ===");
    AlertRule rule = new AlertRule("checkout p99 > 500ms", 500, 3);
    System.out.println("  rule: " + rule.name() + " for " + rule.forTicks() + " ticks");
    double[] p99Series = {200, 200, 600, 200, 600, 600, 600};
    IntStream.range(0, p99Series.length)
        .forEach(
            tick -> {
              AlertState state = rule.evaluate(p99Series[tick]);
              String note =
                  state == AlertState.FIRING
                      ? "  <-- PAGE on-call"
                      : state == AlertState.PENDING ? "  (breach, waiting out for-duration)" : "";
              System.out.printf(
                  "   tick %d  p99=%.0fms -> %-8s%s%n", tick, p99Series[tick], state, note);
            });
    System.out.println(
        "  the single blip at tick 2 never paged; the sustained breach fires at tick 6");
  }

  private static double sampleLatency(Random random) {
    int bucket = random.nextInt(100);
    if (bucket < 90) {
      return 10 + random.nextInt(60);
    }
    if (bucket < 99) {
      return 120 + random.nextInt(200);
    }
    return 500 + random.nextInt(500);
  }
}

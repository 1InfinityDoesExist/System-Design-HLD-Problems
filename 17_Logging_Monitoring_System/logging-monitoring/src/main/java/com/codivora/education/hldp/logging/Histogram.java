package com.codivora.education.hldp.logging;

import java.util.stream.IntStream;

final class Histogram {
  private final double[] bounds;
  private final long[] counts;
  private long total = 0;
  private double sum = 0;

  Histogram(double[] bounds) {
    this.bounds = bounds;
    this.counts = new long[bounds.length + 1];
  }

  void observe(double value) {
    sum += value;
    total++;
    int bucket =
        IntStream.range(0, bounds.length)
            .filter(i -> value <= bounds[i])
            .findFirst()
            .orElse(bounds.length);
    counts[bucket]++;
  }

  long count() {
    return total;
  }

  double sum() {
    return sum;
  }

  double mean() {
    return total == 0 ? 0 : sum / total;
  }

  double quantile(double q) {
    if (total == 0) {
      return 0;
    }
    double rank = q * total;
    long cumulative = 0;
    double lower = 0;
    for (int i = 0; i < counts.length; i++) {
      long bucketCount = counts[i];
      if (cumulative + bucketCount >= rank) {
        double upper = i < bounds.length ? bounds[i] : bounds[bounds.length - 1];
        if (bucketCount == 0) {
          return upper;
        }
        double fractionWithinBucket = (rank - cumulative) / bucketCount;
        return lower + (upper - lower) * fractionWithinBucket;
      }
      cumulative += bucketCount;
      lower = i < bounds.length ? bounds[i] : lower;
    }
    return bounds[bounds.length - 1];
  }
}

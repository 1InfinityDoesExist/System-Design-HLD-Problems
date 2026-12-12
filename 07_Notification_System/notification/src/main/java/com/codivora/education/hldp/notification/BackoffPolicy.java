package com.codivora.education.hldp.notification;

import java.util.Random;

final class BackoffPolicy {
  private final long baseSeconds;
  private final Random jitter;

  BackoffPolicy(long baseSeconds, long seed) {
    this.baseSeconds = baseSeconds;
    this.jitter = new Random(seed);
  }

  long delaySeconds(int attempt) {
    return baseSeconds * (1L << (attempt - 1)) + jitter.nextInt((int) baseSeconds + 1);
  }
}

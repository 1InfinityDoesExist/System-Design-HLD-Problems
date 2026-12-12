package com.codivora.education.hldp.ratelimiter;

import java.util.concurrent.atomic.AtomicLong;

final class ManualClock implements Clock {
  private final AtomicLong millis;

  ManualClock(long startMillis) {
    this.millis = new AtomicLong(startMillis);
  }

  @Override
  public long millis() {
    return millis.get();
  }

  void set(long value) {
    millis.set(value);
  }
}

package com.codivora.education.hldp.ratelimiter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class FixedWindowLimiter implements RateLimiter {
  private final int limit;
  private final long windowMillis;
  private final Clock clock;
  private final Map<String, long[]> state = new ConcurrentHashMap<>();

  FixedWindowLimiter(int limit, long windowMillis, Clock clock) {
    this.limit = limit;
    this.windowMillis = windowMillis;
    this.clock = clock;
  }

  @Override
  public boolean allow(String clientId) {
    long now = clock.millis();
    long windowId = now / windowMillis;
    long[] cell = state.computeIfAbsent(clientId, key -> new long[] {windowId, 0});
    synchronized (cell) {
      if (cell[0] != windowId) {
        cell[0] = windowId;
        cell[1] = 0;
      }
      cell[1]++;
      return cell[1] <= limit;
    }
  }

  @Override
  public String name() {
    return "fixed-window";
  }
}

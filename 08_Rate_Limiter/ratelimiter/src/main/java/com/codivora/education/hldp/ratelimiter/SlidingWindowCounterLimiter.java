package com.codivora.education.hldp.ratelimiter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class SlidingWindowCounterLimiter implements RateLimiter {
  private final int limit;
  private final long windowMillis;
  private final Clock clock;
  private final Map<String, long[]> state = new ConcurrentHashMap<>();

  SlidingWindowCounterLimiter(int limit, long windowMillis, Clock clock) {
    this.limit = limit;
    this.windowMillis = windowMillis;
    this.clock = clock;
  }

  @Override
  public boolean allow(String clientId) {
    long now = clock.millis();
    long windowId = now / windowMillis;
    long[] cell = state.computeIfAbsent(clientId, key -> new long[] {windowId, 0, 0});
    synchronized (cell) {
      if (cell[0] != windowId) {
        cell[1] = windowId == cell[0] + 1 ? cell[2] : 0;
        cell[2] = 0;
        cell[0] = windowId;
      }
      double elapsed = now % windowMillis;
      double weight = (windowMillis - elapsed) / windowMillis;
      double estimate = cell[1] * weight + cell[2];
      if (estimate < limit) {
        cell[2]++;
        return true;
      }
      return false;
    }
  }

  @Override
  public String name() {
    return "sliding-window-counter";
  }
}

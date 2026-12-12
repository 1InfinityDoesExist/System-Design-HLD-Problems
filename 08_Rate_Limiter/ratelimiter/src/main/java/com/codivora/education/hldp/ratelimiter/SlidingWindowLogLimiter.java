package com.codivora.education.hldp.ratelimiter;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class SlidingWindowLogLimiter implements RateLimiter {
  private final int limit;
  private final long windowMillis;
  private final Clock clock;
  private final Map<String, Deque<Long>> log = new ConcurrentHashMap<>();

  SlidingWindowLogLimiter(int limit, long windowMillis, Clock clock) {
    this.limit = limit;
    this.windowMillis = windowMillis;
    this.clock = clock;
  }

  @Override
  public boolean allow(String clientId) {
    long now = clock.millis();
    Deque<Long> timestamps = log.computeIfAbsent(clientId, key -> new ArrayDeque<>());
    synchronized (timestamps) {
      long cutoff = now - windowMillis;
      while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
        timestamps.pollFirst();
      }
      if (timestamps.size() < limit) {
        timestamps.addLast(now);
        return true;
      }
      return false;
    }
  }

  @Override
  public String name() {
    return "sliding-window-log";
  }
}

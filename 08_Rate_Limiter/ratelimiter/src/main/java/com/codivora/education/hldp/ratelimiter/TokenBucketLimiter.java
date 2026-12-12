package com.codivora.education.hldp.ratelimiter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class TokenBucketLimiter implements RateLimiter {
  private final double capacity;
  private final double refillPerMilli;
  private final Clock clock;
  private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

  TokenBucketLimiter(double capacity, double refillPerSecond, Clock clock) {
    this.capacity = capacity;
    this.refillPerMilli = refillPerSecond / 1000.0;
    this.clock = clock;
  }

  @Override
  public boolean allow(String clientId) {
    Bucket bucket = buckets.computeIfAbsent(clientId, key -> new Bucket(capacity, clock.millis()));
    return bucket.tryConsume(clock.millis(), capacity, refillPerMilli);
  }

  @Override
  public String name() {
    return "token-bucket";
  }

  private static final class Bucket {
    private double tokens;
    private long lastRefillMillis;

    Bucket(double tokens, long lastRefillMillis) {
      this.tokens = tokens;
      this.lastRefillMillis = lastRefillMillis;
    }

    synchronized boolean tryConsume(long now, double capacity, double refillPerMilli) {
      double elapsed = now - lastRefillMillis;
      tokens = Math.min(capacity, tokens + elapsed * refillPerMilli);
      lastRefillMillis = now;
      if (tokens >= 1.0) {
        tokens -= 1.0;
        return true;
      }
      return false;
    }
  }
}

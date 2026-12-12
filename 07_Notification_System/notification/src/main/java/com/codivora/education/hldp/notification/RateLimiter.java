package com.codivora.education.hldp.notification;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class RateLimiter {
  private final int capacity;
  private final Map<String, Integer> tokens = new ConcurrentHashMap<>();

  RateLimiter(int capacity) {
    this.capacity = capacity;
  }

  boolean tryConsume(String userId, Channel channel, Priority priority) {
    if (priority.bypassesRateLimit()) {
      return true;
    }
    String key = userId + ":" + channel;
    return tokens.merge(key, 1, Integer::sum) <= capacity;
  }
}

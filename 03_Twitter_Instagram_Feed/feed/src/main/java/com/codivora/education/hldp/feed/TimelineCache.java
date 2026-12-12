package com.codivora.education.hldp.feed;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class TimelineCache {
  private final Map<String, Deque<String>> feeds = new ConcurrentHashMap<>();
  private final int cap;

  TimelineCache(int cap) {
    this.cap = cap;
  }

  void push(String userId, String postId) {
    Deque<String> feed = feeds.computeIfAbsent(userId, key -> new ArrayDeque<>());
    feed.addFirst(postId);
    if (feed.size() > cap) {
      feed.removeLast();
    }
  }

  List<String> page(String userId, int limit) {
    return feeds.getOrDefault(userId, new ArrayDeque<>()).stream().limit(limit).toList();
  }

  boolean isEmpty(String userId) {
    return feeds.getOrDefault(userId, new ArrayDeque<>()).isEmpty();
  }

  void evict(String userId) {
    feeds.remove(userId);
  }
}

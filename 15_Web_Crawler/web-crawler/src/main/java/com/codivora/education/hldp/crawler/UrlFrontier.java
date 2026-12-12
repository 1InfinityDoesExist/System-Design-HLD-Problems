package com.codivora.education.hldp.crawler;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

final class UrlFrontier {
  record Entry(String url, String host, int depth, int priority) {}

  private final Map<String, Deque<Entry>> backQueues = new HashMap<>();
  private final Map<String, Long> nextAllowed = new HashMap<>();

  void add(Entry entry) {
    backQueues.computeIfAbsent(entry.host(), ignored -> new ArrayDeque<>()).add(entry);
    nextAllowed.putIfAbsent(entry.host(), 0L);
  }

  boolean hasWork() {
    return backQueues.values().stream().anyMatch(queue -> !queue.isEmpty());
  }

  long earliestReadyTime() {
    return backQueues.entrySet().stream()
        .filter(e -> !e.getValue().isEmpty())
        .mapToLong(e -> nextAllowed.get(e.getKey()))
        .min()
        .orElse(0L);
  }

  Entry poll(long now) {
    String host =
        backQueues.entrySet().stream()
            .filter(e -> !e.getValue().isEmpty() && nextAllowed.get(e.getKey()) <= now)
            .max(
                Comparator.<Map.Entry<String, Deque<Entry>>>comparingInt(
                        e -> e.getValue().peek().priority())
                    .thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElseThrow();
    return backQueues.get(host).poll();
  }

  void rearm(String host, long nextAllowedTime) {
    nextAllowed.put(host, nextAllowedTime);
  }
}

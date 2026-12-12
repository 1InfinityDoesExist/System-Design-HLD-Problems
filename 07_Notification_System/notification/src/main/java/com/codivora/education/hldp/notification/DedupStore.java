package com.codivora.education.hldp.notification;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class DedupStore {
  private final Map<String, SendState> state = new ConcurrentHashMap<>();

  boolean firstSeen(String key) {
    return state.putIfAbsent(key, SendState.NONE) == null;
  }

  void mark(String key, SendState next) {
    state.put(key, next);
  }

  SendState state(String key) {
    return state.getOrDefault(key, SendState.NONE);
  }
}

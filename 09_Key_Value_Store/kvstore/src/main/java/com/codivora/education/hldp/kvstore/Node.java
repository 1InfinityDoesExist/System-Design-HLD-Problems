package com.codivora.education.hldp.kvstore;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

final class Node {
  private final String id;
  private final Map<String, VersionedValue> store = new ConcurrentHashMap<>();
  private final Map<String, Map<String, VersionedValue>> hints = new ConcurrentHashMap<>();
  private boolean up = true;

  Node(String id) {
    this.id = id;
  }

  String id() {
    return id;
  }

  boolean isUp() {
    return up;
  }

  void setUp(boolean up) {
    this.up = up;
  }

  void store(String key, VersionedValue value) {
    store.merge(
        key,
        value,
        (existing, incoming) -> incoming.version() >= existing.version() ? incoming : existing);
  }

  Optional<VersionedValue> get(String key) {
    return Optional.ofNullable(store.get(key));
  }

  void storeHint(String intendedOwner, String key, VersionedValue value) {
    hints.computeIfAbsent(intendedOwner, owner -> new ConcurrentHashMap<>()).put(key, value);
  }

  Map<String, VersionedValue> drainHints(String intendedOwner) {
    Map<String, VersionedValue> pending = hints.remove(intendedOwner);
    return pending == null ? Map.of() : pending;
  }
}

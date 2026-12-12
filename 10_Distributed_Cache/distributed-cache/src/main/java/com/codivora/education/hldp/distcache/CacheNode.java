package com.codivora.education.hldp.distcache;

import java.util.Optional;

final class CacheNode {
  private final String id;
  private final LruCache store;

  CacheNode(String id, int capacity) {
    this.id = id;
    this.store = new LruCache(capacity);
  }

  String id() {
    return id;
  }

  Optional<String> get(String key) {
    return store.get(key);
  }

  Optional<String> put(String key, String value) {
    return store.put(key, value);
  }

  boolean remove(String key) {
    return store.remove(key);
  }
}

package com.codivora.education.hldp.distcache;

import java.util.List;
import java.util.Optional;

final class DistributedCache {
  private final ConsistentHashRing ring;
  private final BackingStore store;
  private final int replicaCount;
  private int hits = 0;
  private int misses = 0;

  DistributedCache(ConsistentHashRing ring, BackingStore store, int replicaCount) {
    this.ring = ring;
    this.store = store;
    this.replicaCount = replicaCount;
  }

  Optional<String> readThrough(String key) {
    List<CacheNode> replicas = ring.replicasFor(key, replicaCount);
    Optional<String> cached =
        replicas.stream().map(node -> node.get(key)).flatMap(Optional::stream).findFirst();
    if (cached.isPresent()) {
      hits++;
      return cached;
    }
    misses++;
    Optional<String> loaded = store.read(key);
    loaded.ifPresent(value -> replicas.forEach(node -> node.put(key, value)));
    return loaded;
  }

  void writeThrough(String key, String value) {
    store.write(key, value);
    ring.replicasFor(key, replicaCount).forEach(node -> node.put(key, value));
  }

  void writeInvalidate(String key, String value) {
    store.write(key, value);
    ring.replicasFor(key, replicaCount).forEach(node -> node.remove(key));
  }

  String owners(String key) {
    return ring.replicasFor(key, replicaCount).stream()
        .map(CacheNode::id)
        .reduce((a, b) -> a + "," + b)
        .orElse("<none>");
  }

  int hits() {
    return hits;
  }

  int misses() {
    return misses;
  }
}

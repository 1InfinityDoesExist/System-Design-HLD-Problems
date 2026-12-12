package com.codivora.education.hldp.kvstore;

import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.stream.IntStream;
import java.util.stream.Stream;

final class ConsistentHashRing {
  private final int virtualNodes;
  private final NavigableMap<Long, String> ring = new TreeMap<>();

  ConsistentHashRing(int virtualNodes) {
    this.virtualNodes = virtualNodes;
  }

  void addNode(String nodeId) {
    IntStream.range(0, virtualNodes)
        .forEach(vnode -> ring.put(Hashing.hash(nodeId + "#" + vnode), nodeId));
  }

  void removeNode(String nodeId) {
    ring.values().removeIf(id -> id.equals(nodeId));
  }

  List<String> preferenceList(String key, int count) {
    long point = Hashing.hash(key);
    return Stream.concat(
            ring.tailMap(point, true).values().stream(),
            ring.headMap(point, false).values().stream())
        .distinct()
        .limit(count)
        .toList();
  }

  String primary(String key) {
    return preferenceList(key, 1).get(0);
  }
}

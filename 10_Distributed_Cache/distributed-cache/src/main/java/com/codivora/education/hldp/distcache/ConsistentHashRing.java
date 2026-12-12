package com.codivora.education.hldp.distcache;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.IntStream;

final class ConsistentHashRing {
  private final int virtualNodes;
  private final TreeMap<Long, CacheNode> ring = new TreeMap<>();

  ConsistentHashRing(int virtualNodes) {
    this.virtualNodes = virtualNodes;
  }

  void addNode(CacheNode node) {
    tokens(node.id()).forEach(token -> ring.put(token, node));
  }

  void removeNode(String nodeId) {
    tokens(nodeId).forEach(ring::remove);
  }

  CacheNode primaryFor(String key) {
    return replicasFor(key, 1).get(0);
  }

  List<CacheNode> replicasFor(String key, int replicaCount) {
    if (ring.isEmpty()) {
      throw new IllegalStateException("ring has no nodes");
    }
    long point = hash(key);
    List<CacheNode> chosen = new ArrayList<>();
    SortedMap<Long, CacheNode> clockwise = ring.tailMap(point);
    walk(clockwise.values(), chosen, replicaCount);
    walk(ring.values(), chosen, replicaCount);
    return chosen;
  }

  private void walk(Iterable<CacheNode> candidates, List<CacheNode> chosen, int replicaCount) {
    for (CacheNode node : candidates) {
      if (chosen.size() == replicaCount) {
        return;
      }
      if (!chosen.contains(node)) {
        chosen.add(node);
      }
    }
  }

  private List<Long> tokens(String nodeId) {
    return IntStream.range(0, virtualNodes).mapToObj(i -> hash(nodeId + "#vn" + i)).toList();
  }

  private static long hash(String value) {
    try {
      byte[] digest =
          MessageDigest.getInstance("MD5").digest(value.getBytes(StandardCharsets.UTF_8));
      return ((long) (digest[0] & 0xff) << 56)
          | ((long) (digest[1] & 0xff) << 48)
          | ((long) (digest[2] & 0xff) << 40)
          | ((long) (digest[3] & 0xff) << 32)
          | ((long) (digest[4] & 0xff) << 24)
          | ((long) (digest[5] & 0xff) << 16)
          | ((long) (digest[6] & 0xff) << 8)
          | (digest[7] & 0xff);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}

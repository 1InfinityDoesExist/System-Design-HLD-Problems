package com.codivora.education.hldp.kvstore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

final class KeyValueStore {
  private final ConsistentHashRing ring;
  private final Map<String, Node> nodes = new LinkedHashMap<>();
  private final int n;
  private final int w;
  private final int r;
  private final AtomicLong versionClock = new AtomicLong();

  KeyValueStore(List<String> nodeIds, int n, int w, int r, int virtualNodes) {
    this.ring = new ConsistentHashRing(virtualNodes);
    this.n = n;
    this.w = w;
    this.r = r;
    nodeIds.forEach(
        id -> {
          nodes.put(id, new Node(id));
          ring.addNode(id);
        });
  }

  PutResult put(String key, String value) {
    long version = versionClock.incrementAndGet();
    VersionedValue versioned = new VersionedValue(value, version);
    List<String> preferenceList = ring.preferenceList(key, n);
    List<String> fallback =
        ring.preferenceList(key, nodes.size()).stream()
            .filter(id -> !preferenceList.contains(id))
            .filter(id -> nodes.get(id).isUp())
            .collect(Collectors.toCollection(ArrayList::new));

    List<String> written = new ArrayList<>();
    List<String> hinted = new ArrayList<>();
    for (String owner : preferenceList) {
      Node node = nodes.get(owner);
      if (node.isUp()) {
        node.store(key, versioned);
        written.add(owner);
      } else if (!fallback.isEmpty()) {
        String holder = fallback.remove(0);
        nodes.get(holder).storeHint(owner, key, versioned);
        hinted.add(holder + "(for " + owner + ")");
      }
    }
    return new PutResult(
        version, preferenceList, written, hinted, written.size() + hinted.size() >= w);
  }

  ReadResult get(String key) {
    List<String> readSet =
        ring.preferenceList(key, n).stream().filter(id -> nodes.get(id).isUp()).limit(r).toList();
    return read(key, readSet);
  }

  ReadResult read(String key, List<String> replicaIds) {
    Map<String, Long> versionsRead =
        replicaIds.stream()
            .map(nodes::get)
            .filter(Node::isUp)
            .filter(node -> node.get(key).isPresent())
            .collect(
                Collectors.toMap(
                    Node::id,
                    node -> node.get(key).orElseThrow().version(),
                    (left, right) -> left,
                    LinkedHashMap::new));

    VersionedValue winner =
        replicaIds.stream()
            .map(nodes::get)
            .filter(Node::isUp)
            .map(node -> node.get(key).orElse(null))
            .filter(Objects::nonNull)
            .max(Comparator.comparingLong(VersionedValue::version))
            .orElse(null);

    List<String> repaired = new ArrayList<>();
    if (winner != null) {
      replicaIds.stream()
          .map(nodes::get)
          .filter(Node::isUp)
          .filter(
              node -> node.get(key).map(value -> value.version() < winner.version()).orElse(true))
          .forEach(
              node -> {
                node.store(key, winner);
                repaired.add(node.id());
              });
    }
    return new ReadResult(winner, versionsRead, repaired);
  }

  void fail(String nodeId) {
    nodes.get(nodeId).setUp(false);
  }

  void recover(String nodeId) {
    Node recovered = nodes.get(nodeId);
    recovered.setUp(true);
    nodes.values().stream()
        .flatMap(holder -> holder.drainHints(nodeId).entrySet().stream())
        .forEach(hint -> recovered.store(hint.getKey(), hint.getValue()));
  }

  List<String> preferenceList(String key) {
    return ring.preferenceList(key, n);
  }

  Optional<VersionedValue> peek(String nodeId, String key) {
    return nodes.get(nodeId).get(key);
  }
}

package com.codivora.education.hldp.distcache;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public final class DistributedCacheDemo {
  private DistributedCacheDemo() {}

  public static void main(String[] args) {
    warmthThroughTopologyChange();
    readThroughAndWriteThrough();
    lruEviction();
    replicationAndNodeDeath();
  }

  private static void warmthThroughTopologyChange() {
    System.out.println("=== A. Staying WARM: consistent hashing remaps only ~1/N on scale-up ===");
    List<String> keys = IntStream.range(0, 2000).mapToObj(i -> "user:" + i).toList();

    ConsistentHashRing ring = new ConsistentHashRing(200);
    List.of("N1", "N2", "N3", "N4").forEach(id -> ring.addNode(new CacheNode(id, 100_000)));

    Map<String, String> before =
        keys.stream().collect(Collectors.toMap(Function.identity(), k -> ring.primaryFor(k).id()));
    System.out.println("  4 nodes, key distribution: " + distribution(before));

    ring.addNode(new CacheNode("N5", 100_000));
    Map<String, String> after =
        keys.stream().collect(Collectors.toMap(Function.identity(), k -> ring.primaryFor(k).id()));

    long moved = keys.stream().filter(k -> !before.get(k).equals(after.get(k))).count();
    long modNMoved =
        keys.stream()
            .filter(k -> (Math.floorMod(k.hashCode(), 4)) != Math.floorMod(k.hashCode(), 5))
            .count();
    System.out.printf(
        "  added N5 -> consistent-hash remapped %d/%d keys (%.1f%%) : cache stays ~%.0f%% warm%n",
        moved, keys.size(), 100.0 * moved / keys.size(), 100.0 - 100.0 * moved / keys.size());
    System.out.printf(
        "  naive hash%%N would have remapped %d/%d keys (%.1f%%) -> near-total COLD START -> DB melts%n%n",
        modNMoved, keys.size(), 100.0 * modNMoved / keys.size());
  }

  private static void readThroughAndWriteThrough() {
    System.out.println("=== B. Read-through / write-through with delete-on-write invalidation ===");
    ConsistentHashRing ring = new ConsistentHashRing(200);
    List.of("N1", "N2", "N3").forEach(id -> ring.addNode(new CacheNode(id, 1000)));
    BackingStore store = new BackingStore();
    store.write("product:9", "Widget v1");
    DistributedCache cache = new DistributedCache(ring, store, 1);

    System.out.println(
        "  get product:9 (cold) -> "
            + cache.readThrough("product:9").orElse("<none>")
            + "  [dbReads="
            + store.reads()
            + " misses="
            + cache.misses()
            + "]");
    System.out.println(
        "  get product:9 (warm) -> "
            + cache.readThrough("product:9").orElse("<none>")
            + "  [dbReads="
            + store.reads()
            + " hits="
            + cache.hits()
            + "]");

    cache.writeThrough("product:9", "Widget v2");
    System.out.println(
        "  write-through v2 -> get -> "
            + cache.readThrough("product:9").orElse("<none>")
            + "  [dbReads="
            + store.reads()
            + " : served from cache, no DB read]");

    cache.writeInvalidate("product:9", "Widget v3");
    System.out.println(
        "  write+DELETE (invalidate) v3 -> get -> "
            + cache.readThrough("product:9").orElse("<none>")
            + "  [dbReads="
            + store.reads()
            + " : forced clean reload from DB]");
    System.out.println(
        "  delete-on-write beats update-on-write: it collapses racy writers to a miss\n");
  }

  private static void lruEviction() {
    System.out.println("=== C. Per-node LRU eviction (hashmap + doubly-linked list, O(1)) ===");
    LruCache node = new LruCache(3);
    node.put("a", "1");
    node.put("b", "2");
    node.put("c", "3");
    node.get("a");
    System.out.println("  cap=3, inserted a,b,c then touched a (a now most-recent, b is LRU)");
    node.put("d", "4")
        .ifPresent(evicted -> System.out.println("  put d -> evicted LRU key: " + evicted));
    System.out.println(
        "  contains a="
            + node.contains("a")
            + " b="
            + node.contains("b")
            + " c="
            + node.contains("c")
            + " d="
            + node.contains("d")
            + "\n");
  }

  private static void replicationAndNodeDeath() {
    System.out.println("=== D. Selective replication: a node death loses only its slice ===");
    ConsistentHashRing ring = new ConsistentHashRing(200);
    List.of("N1", "N2", "N3", "N4").forEach(id -> ring.addNode(new CacheNode(id, 1000)));
    BackingStore store = new BackingStore();
    store.write("hot:celebrity", "viral-post");
    store.write("cold:obscure", "long-tail");
    DistributedCache cache = new DistributedCache(ring, store, 2);

    cache.readThrough("hot:celebrity");
    cache.readThrough("cold:obscure");
    System.out.println("  hot:celebrity replicas -> " + cache.owners("hot:celebrity"));
    System.out.println("  cold:obscure  replicas -> " + cache.owners("cold:obscure"));

    String deadPrimary = ring.primaryFor("hot:celebrity").id();
    ring.removeNode(deadPrimary);
    System.out.println(
        "  KILL primary "
            + deadPrimary
            + " -> ring promotes the clockwise replica (which still holds the value)");
    System.out.println("  hot:celebrity now owned by -> " + cache.owners("hot:celebrity"));
    int dbBefore = store.reads();
    System.out.println(
        "  get hot:celebrity -> "
            + cache.readThrough("hot:celebrity").orElse("<none>")
            + "  [dbReads delta="
            + (store.reads() - dbBefore)
            + " : served WARM from the replica]");
    System.out.println(
        "  replicate HOT shards only; every replica doubles RAM -> a budget decision");
  }

  private static Map<String, Long> distribution(Map<String, String> assignment) {
    return new TreeMap<>(
        assignment.values().stream()
            .collect(Collectors.groupingBy(Function.identity(), Collectors.counting())));
  }
}

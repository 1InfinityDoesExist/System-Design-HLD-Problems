package com.codivora.education.hldp.kvstore;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public final class KeyValueStoreDemo {
  private static final int VNODES = 150;
  private static final List<String> KEYS =
      IntStream.range(0, 12000).mapToObj(i -> "key" + i).toList();

  private KeyValueStoreDemo() {}

  public static void main(String[] args) {
    ringPlacement();
    rebalancing();
    quorumAndReadRepair();
    eventualConsistency();
    sloppyQuorumHintedHandoff();
  }

  private static void ringPlacement() {
    System.out.println("=== A. Consistent hashing ring + virtual nodes (placement) ===");
    ConsistentHashRing ring = new ConsistentHashRing(VNODES);
    List.of("A", "B", "C", "D").forEach(ring::addNode);
    System.out.println(
        "    preference list for 'user:42' (N=3) -> " + ring.preferenceList("user:42", 3));
    Map<String, Long> distribution =
        KEYS.stream()
            .collect(Collectors.groupingBy(ring::primary, TreeMap::new, Collectors.counting()));
    System.out.println("    primary-owner spread of " + KEYS.size() + " keys -> " + distribution);
    System.out.println("    (150 vnodes/node -> even arcs, no lumpy load)");
  }

  private static void rebalancing() {
    System.out.println("\n=== B. Adding a node moves only ~1/N of keys ===");
    ConsistentHashRing before = ringOf("A", "B", "C", "D");
    ConsistentHashRing after = ringOf("A", "B", "C", "D", "E");
    long movedRing =
        KEYS.stream().filter(key -> !before.primary(key).equals(after.primary(key))).count();

    List<String> four = List.of("A", "B", "C", "D");
    List<String> five = List.of("A", "B", "C", "D", "E");
    long movedModulo =
        KEYS.stream()
            .filter(
                key ->
                    !four.get((int) (Hashing.hash(key) % 4))
                        .equals(five.get((int) (Hashing.hash(key) % 5))))
            .count();

    System.out.printf(
        "    consistent hashing: %d/%d keys moved (%.0f%%) when 4 nodes -> 5%n",
        movedRing, KEYS.size(), 100.0 * movedRing / KEYS.size());
    System.out.printf(
        "    naive hash%%N:       %d/%d keys moved (%.0f%%) -> near-total reshuffle%n",
        movedModulo, KEYS.size(), 100.0 * movedModulo / KEYS.size());
  }

  private static void quorumAndReadRepair() {
    System.out.println(
        "\n=== C. N=3 W=2 R=2 (W+R>N): overlap guarantees a fresh read + repair ===");
    KeyValueStore store = new KeyValueStore(List.of("A", "B", "C"), 3, 2, 2, VNODES);
    String key = "cart:99";
    List<String> prefs = store.preferenceList(key);
    System.out.println("    preference list -> " + prefs);
    store.put(key, "v1");

    String lagging = prefs.get(2);
    store.fail(lagging);
    PutResult write = store.put(key, "v2");
    System.out.println(
        "    put v2 with "
            + lagging
            + " down -> written "
            + write.written()
            + ", acks="
            + write.acks()
            + " (>=W) -> OK; "
            + lagging
            + " still holds v1");
    store.recover(lagging);

    String slow = prefs.get(0);
    store.fail(slow);
    ReadResult read = store.get(key);
    System.out.println(
        "    get reads R=2 "
            + read.versionsRead()
            + " -> winner "
            + read.display()
            + "; read-repair pushed to "
            + read.repaired());
    store.recover(slow);
    System.out.println(
        "    write set {"
            + prefs.get(0)
            + ","
            + prefs.get(1)
            + "} overlaps read set at "
            + prefs.get(1)
            + " -> the read cannot miss v2");
  }

  private static void eventualConsistency() {
    System.out.println("\n=== D. N=3 W=1 R=1 (W+R<=N): faster, but reads can be stale ===");
    KeyValueStore store = new KeyValueStore(List.of("A", "B", "C"), 3, 1, 1, VNODES);
    String key = "sess:7";
    List<String> prefs = store.preferenceList(key);
    store.put(key, "v1");
    store.fail(prefs.get(1));
    store.fail(prefs.get(2));
    store.put(key, "v2");
    store.recover(prefs.get(1));
    store.recover(prefs.get(2));

    ReadResult stale = store.read(key, List.of(prefs.get(2)));
    ReadResult fresh = store.read(key, List.of(prefs.get(0)));
    System.out.println("    read R=1 from " + prefs.get(2) + " -> " + stale.display() + " (STALE)");
    System.out.println("    read R=1 from " + prefs.get(0) + " -> " + fresh.display() + " (fresh)");
    System.out.println(
        "    W+R=2 <= 3 -> no overlap guarantee; anti-entropy/read-repair converge later");
  }

  private static void sloppyQuorumHintedHandoff() {
    System.out.println(
        "\n=== E. Sloppy quorum + hinted handoff (stay writable through an outage) ===");
    KeyValueStore store = new KeyValueStore(List.of("A", "B", "C", "D"), 3, 2, 2, VNODES);
    String key = "order:5";
    List<String> prefs = store.preferenceList(key);
    String down = prefs.get(2);
    store.fail(down);
    PutResult write = store.put(key, "v1");
    System.out.println(
        "    "
            + down
            + " down; put v1 -> written "
            + write.written()
            + ", hinted "
            + write.hinted()
            + ", acked="
            + write.acked());
    System.out.println("    " + down + " holds before recovery -> " + store.peek(down, key));
    store.recover(down);
    System.out.println(
        "    after recovery the hint is replayed -> " + down + " holds " + store.peek(down, key));
  }

  private static ConsistentHashRing ringOf(String... nodeIds) {
    ConsistentHashRing ring = new ConsistentHashRing(VNODES);
    List.of(nodeIds).forEach(ring::addNode);
    return ring;
  }
}

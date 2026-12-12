package com.codivora.education.hldp.leaderboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Random;

final class SkipList {
  private static final int MAX_LEVEL = 16;

  private static final class Node {
    final String member;
    final long key;
    final Node[] forward;
    final long[] span;

    Node(int level, String member, long key) {
      this.member = member;
      this.key = key;
      this.forward = new Node[level];
      this.span = new long[level];
    }
  }

  private final Node head = new Node(MAX_LEVEL, null, Long.MAX_VALUE);
  private final Map<String, Long> keyOf = new HashMap<>();
  private final Random random = new Random(7);
  private int level = 1;
  private long size = 0;

  void upsert(String member, long key) {
    Long existing = keyOf.get(member);
    if (existing != null) {
      delete(member, existing);
    }
    insert(member, key);
    keyOf.put(member, key);
  }

  boolean contains(String member) {
    return keyOf.containsKey(member);
  }

  long size() {
    return size;
  }

  int levels() {
    return level;
  }

  OptionalInt rankOf(String member) {
    Long key = keyOf.get(member);
    if (key == null) {
      return OptionalInt.empty();
    }
    long rank = 0;
    Node x = head;
    for (int i = level - 1; i >= 0; i--) {
      while (x.forward[i] != null && ranksBefore(x.forward[i], key, member)) {
        rank += x.span[i];
        x = x.forward[i];
      }
      if (x.forward[i] != null && x.forward[i].key == key && x.forward[i].member.equals(member)) {
        return OptionalInt.of((int) (rank + x.span[i] - 1));
      }
    }
    return OptionalInt.empty();
  }

  List<String> topK(int k) {
    return range(0, k - 1);
  }

  List<String> range(int startRank, int endRank) {
    List<String> result = new ArrayList<>();
    int clampedEnd = (int) Math.min(endRank, size - 1);
    Node node = elementByRank(startRank + 1);
    while (node != null && startRank <= clampedEnd) {
      result.add(node.member);
      node = node.forward[0];
      startRank++;
    }
    return result;
  }

  private Node elementByRank(int rank) {
    long traversed = 0;
    Node x = head;
    for (int i = level - 1; i >= 0; i--) {
      while (x.forward[i] != null && traversed + x.span[i] <= rank) {
        traversed += x.span[i];
        x = x.forward[i];
      }
      if (traversed == rank) {
        return x;
      }
    }
    return null;
  }

  private void insert(String member, long key) {
    Node[] update = new Node[MAX_LEVEL];
    long[] rank = new long[MAX_LEVEL];
    Node x = head;
    for (int i = level - 1; i >= 0; i--) {
      rank[i] = i == level - 1 ? 0 : rank[i + 1];
      while (x.forward[i] != null && ranksBefore(x.forward[i], key, member)) {
        rank[i] += x.span[i];
        x = x.forward[i];
      }
      update[i] = x;
    }
    int newLevel = randomLevel();
    if (newLevel > level) {
      for (int i = level; i < newLevel; i++) {
        rank[i] = 0;
        update[i] = head;
        update[i].span[i] = size;
      }
      level = newLevel;
    }
    Node node = new Node(newLevel, member, key);
    for (int i = 0; i < newLevel; i++) {
      node.forward[i] = update[i].forward[i];
      update[i].forward[i] = node;
      node.span[i] = update[i].span[i] - (rank[0] - rank[i]);
      update[i].span[i] = (rank[0] - rank[i]) + 1;
    }
    for (int i = newLevel; i < level; i++) {
      update[i].span[i]++;
    }
    size++;
  }

  private void delete(String member, long key) {
    Node[] update = new Node[MAX_LEVEL];
    Node x = head;
    for (int i = level - 1; i >= 0; i--) {
      while (x.forward[i] != null && ranksBefore(x.forward[i], key, member)) {
        x = x.forward[i];
      }
      update[i] = x;
    }
    x = x.forward[0];
    if (x == null || x.key != key || !x.member.equals(member)) {
      return;
    }
    for (int i = 0; i < level; i++) {
      if (update[i].forward[i] == x) {
        update[i].span[i] += x.span[i] - 1;
        update[i].forward[i] = x.forward[i];
      } else {
        update[i].span[i]--;
      }
    }
    while (level > 1 && head.forward[level - 1] == null) {
      level--;
    }
    size--;
  }

  private boolean ranksBefore(Node node, long key, String member) {
    return node.key > key || (node.key == key && node.member.compareTo(member) < 0);
  }

  private int randomLevel() {
    int newLevel = 1;
    while (newLevel < MAX_LEVEL && random.nextDouble() < 0.5) {
      newLevel++;
    }
    return newLevel;
  }
}

package com.codivora.education.hldp.distcache;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

final class LruCache {
  private static final class Node {
    final String key;
    String value;
    Node prev;
    Node next;

    Node(String key, String value) {
      this.key = key;
      this.value = value;
    }
  }

  private final int capacity;
  private final Map<String, Node> index = new HashMap<>();
  private final Node head = new Node(null, null);
  private final Node tail = new Node(null, null);

  LruCache(int capacity) {
    if (capacity < 1) {
      throw new IllegalArgumentException("capacity must be >= 1");
    }
    this.capacity = capacity;
    head.next = tail;
    tail.prev = head;
  }

  Optional<String> get(String key) {
    Node node = index.get(key);
    if (node == null) {
      return Optional.empty();
    }
    moveToFront(node);
    return Optional.of(node.value);
  }

  Optional<String> put(String key, String value) {
    Node existing = index.get(key);
    if (existing != null) {
      existing.value = value;
      moveToFront(existing);
      return Optional.empty();
    }
    Node node = new Node(key, value);
    index.put(key, node);
    linkFront(node);
    if (index.size() > capacity) {
      return Optional.of(evictTail());
    }
    return Optional.empty();
  }

  boolean remove(String key) {
    Node node = index.remove(key);
    if (node == null) {
      return false;
    }
    unlink(node);
    return true;
  }

  boolean contains(String key) {
    return index.containsKey(key);
  }

  private String evictTail() {
    Node victim = tail.prev;
    unlink(victim);
    index.remove(victim.key);
    return victim.key;
  }

  private void moveToFront(Node node) {
    unlink(node);
    linkFront(node);
  }

  private void linkFront(Node node) {
    node.prev = head;
    node.next = head.next;
    head.next.prev = node;
    head.next = node;
  }

  private void unlink(Node node) {
    node.prev.next = node.next;
    node.next.prev = node.prev;
  }
}

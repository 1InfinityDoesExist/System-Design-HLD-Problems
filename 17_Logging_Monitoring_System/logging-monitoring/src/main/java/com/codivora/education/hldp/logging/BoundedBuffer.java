package com.codivora.education.hldp.logging;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

final class BoundedBuffer<T> {
  private final Deque<T> queue = new ArrayDeque<>();
  private final int capacity;
  private long dropped = 0;

  BoundedBuffer(int capacity) {
    this.capacity = capacity;
  }

  boolean offer(T element) {
    if (queue.size() >= capacity) {
      dropped++;
      return false;
    }
    queue.add(element);
    return true;
  }

  List<T> drainUpTo(int max) {
    List<T> drained = new ArrayList<>();
    while (!queue.isEmpty() && drained.size() < max) {
      drained.add(queue.poll());
    }
    return drained;
  }

  int size() {
    return queue.size();
  }

  long dropped() {
    return dropped;
  }
}

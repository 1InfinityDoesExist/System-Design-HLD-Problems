package com.codivora.education.hldp.pastebin;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;
import java.util.stream.Stream;

final class KeyGenerationService {
  private static final int KEY_LENGTH = 6;
  private final Deque<String> pool = new ArrayDeque<>();
  private final Random random;

  KeyGenerationService(int poolSize, Random random) {
    this.random = random;
    replenish(poolSize);
  }

  String next() {
    if (pool.isEmpty()) {
      throw new IllegalStateException("KGS pool exhausted; background replenish would refill it");
    }
    return pool.poll();
  }

  int available() {
    return pool.size();
  }

  private void replenish(int count) {
    Stream.generate(() -> Base62.encode(random.nextLong(), KEY_LENGTH))
        .distinct()
        .filter(key -> !pool.contains(key))
        .limit(count)
        .forEach(pool::add);
  }
}

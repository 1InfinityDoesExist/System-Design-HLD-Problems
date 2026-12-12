package com.codivora.education.hldp.crawler;

import java.util.BitSet;
import java.util.stream.IntStream;

final class BloomFilter {
  private final BitSet bits;
  private final int size;
  private final int hashes;

  BloomFilter(int size, int hashes) {
    this.size = size;
    this.hashes = hashes;
    this.bits = new BitSet(size);
  }

  void add(String value) {
    positions(value).forEach(bits::set);
  }

  boolean mightContain(String value) {
    return positions(value).allMatch(bits::get);
  }

  private IntStream positions(String value) {
    int h1 = value.hashCode();
    int h2 = Integer.rotateLeft(h1, 16) ^ 0x9e3779b9;
    return IntStream.range(0, hashes).map(i -> Math.floorMod(h1 + i * h2, size));
  }
}

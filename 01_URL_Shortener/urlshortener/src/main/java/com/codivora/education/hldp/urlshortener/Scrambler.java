package com.codivora.education.hldp.urlshortener;

final class Scrambler {
  private static final long BITS = 30;
  private static final long MASK = (1L << BITS) - 1;
  private static final long MULTIPLIER = 0x1F1F1F1FL | 1L;

  private Scrambler() {}

  static long scramble(long id) {
    if (id < 0 || id > MASK) {
      throw new IllegalArgumentException("id outside scramble space: " + id);
    }
    return (id * MULTIPLIER) & MASK;
  }
}

package com.codivora.education.hldp.urlshortener;

final class Base62 {
  private static final String CHARSET =
      "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
  private static final int BASE = CHARSET.length();

  private Base62() {}

  static String encode(long id) {
    if (id < 0) {
      throw new IllegalArgumentException("id must be non-negative: " + id);
    }
    if (id == 0) {
      return String.valueOf(CHARSET.charAt(0));
    }
    StringBuilder sb = new StringBuilder();
    long remaining = id;
    while (remaining > 0) {
      sb.append(CHARSET.charAt((int) (remaining % BASE)));
      remaining /= BASE;
    }
    return sb.reverse().toString();
  }

  static long decode(String code) {
    return code.chars()
        .mapToLong(Base62::valueOf)
        .reduce(0L, (accumulator, digit) -> accumulator * BASE + digit);
  }

  private static long valueOf(int character) {
    int index = CHARSET.indexOf(character);
    if (index < 0) {
      throw new IllegalArgumentException("not a base62 character: " + (char) character);
    }
    return index;
  }
}

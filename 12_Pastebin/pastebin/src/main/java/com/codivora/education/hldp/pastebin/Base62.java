package com.codivora.education.hldp.pastebin;

final class Base62 {
  private static final String ALPHABET =
      "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

  private Base62() {}

  static String encode(long value, int length) {
    long remaining = Long.remainderUnsigned(value, pow(length));
    StringBuilder builder = new StringBuilder();
    while (builder.length() < length) {
      builder.append(ALPHABET.charAt((int) Long.remainderUnsigned(remaining, 62)));
      remaining = Long.divideUnsigned(remaining, 62);
    }
    return builder.reverse().toString();
  }

  private static long pow(int length) {
    return java.math.BigInteger.valueOf(62).pow(length).longValue();
  }
}

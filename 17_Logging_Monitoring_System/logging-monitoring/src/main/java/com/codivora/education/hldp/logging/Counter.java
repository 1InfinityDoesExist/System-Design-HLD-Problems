package com.codivora.education.hldp.logging;

final class Counter {
  private long value = 0;

  void increment() {
    value++;
  }

  long value() {
    return value;
  }
}

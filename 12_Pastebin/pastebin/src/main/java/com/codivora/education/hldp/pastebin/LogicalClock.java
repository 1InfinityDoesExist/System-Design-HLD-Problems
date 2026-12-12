package com.codivora.education.hldp.pastebin;

final class LogicalClock {
  private long seconds;

  LogicalClock(long startSeconds) {
    this.seconds = startSeconds;
  }

  long now() {
    return seconds;
  }

  void advance(long delta) {
    seconds += delta;
  }
}

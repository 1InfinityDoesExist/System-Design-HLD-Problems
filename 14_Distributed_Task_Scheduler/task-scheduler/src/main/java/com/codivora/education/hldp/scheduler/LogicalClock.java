package com.codivora.education.hldp.scheduler;

final class LogicalClock {
  private long seconds;

  LogicalClock(long startSeconds) {
    this.seconds = startSeconds;
  }

  long now() {
    return seconds;
  }

  void advanceTo(long target) {
    this.seconds = target;
  }
}

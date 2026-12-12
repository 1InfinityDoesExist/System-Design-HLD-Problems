package com.codivora.education.hldp.scheduler;

final class Job {
  private final String id;
  private final String payload;
  private final int maxAttempts;
  private final long periodSeconds;
  private long nextRun;
  private long scheduledRunTime;
  private JobState state = JobState.PENDING;
  private String owner;
  private long leaseUntil;
  private int attempts = 0;

  Job(String id, String payload, long nextRun, int maxAttempts, long periodSeconds) {
    this.id = id;
    this.payload = payload;
    this.nextRun = nextRun;
    this.maxAttempts = maxAttempts;
    this.periodSeconds = periodSeconds;
  }

  String id() {
    return id;
  }

  String payload() {
    return payload;
  }

  long nextRun() {
    return nextRun;
  }

  void setNextRun(long value) {
    this.nextRun = value;
  }

  long scheduledRunTime() {
    return scheduledRunTime;
  }

  void setScheduledRunTime(long value) {
    this.scheduledRunTime = value;
  }

  JobState state() {
    return state;
  }

  void setState(JobState value) {
    this.state = value;
  }

  String owner() {
    return owner;
  }

  void setOwner(String value) {
    this.owner = value;
  }

  long leaseUntil() {
    return leaseUntil;
  }

  void setLeaseUntil(long value) {
    this.leaseUntil = value;
  }

  int attempts() {
    return attempts;
  }

  void incrementAttempts() {
    this.attempts++;
  }

  void resetAttempts() {
    this.attempts = 0;
  }

  int maxAttempts() {
    return maxAttempts;
  }

  boolean recurring() {
    return periodSeconds > 0;
  }

  long periodSeconds() {
    return periodSeconds;
  }

  String idempotencyKey() {
    return id + "@" + scheduledRunTime;
  }
}

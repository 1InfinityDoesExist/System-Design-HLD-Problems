package com.codivora.education.hldp.scheduler;

import java.util.List;

final class TaskScheduler {
  private final JobStore store;
  private final ExecutionLog executions;
  private final LogicalClock clock;
  private final long backoffBaseSeconds;
  private int effects = 0;

  TaskScheduler(
      JobStore store, ExecutionLog executions, LogicalClock clock, long backoffBaseSeconds) {
    this.store = store;
    this.executions = executions;
    this.clock = clock;
    this.backoffBaseSeconds = backoffBaseSeconds;
  }

  void submitOneShot(String id, String payload, long runAt, int maxAttempts) {
    store.submit(new Job(id, payload, runAt, maxAttempts, 0));
  }

  void submitRecurring(String id, String payload, long firstRunAt, long periodSeconds) {
    store.submit(new Job(id, payload, firstRunAt, 1, periodSeconds));
  }

  List<Job> dispatch(String workerId, long leaseSeconds) {
    return store.claimDue(clock.now(), workerId, leaseSeconds, Integer.MAX_VALUE);
  }

  String deliver(Job job) {
    return executions.claim(job.idempotencyKey()) ? effect(job) : "DEDUPED";
  }

  void ack(Job job) {
    store.complete(job);
  }

  void reportFailure(Job job) {
    store.fail(job, clock.now(), backoffBaseSeconds);
  }

  void heartbeat(Job job, long leaseSeconds) {
    store.heartbeat(job, clock.now(), leaseSeconds);
  }

  List<Job> reap() {
    return store.reapExpiredLeases(clock.now());
  }

  void advanceTo(long second) {
    clock.advanceTo(second);
  }

  long now() {
    return clock.now();
  }

  int effects() {
    return effects;
  }

  List<Job> deadLetters() {
    return store.deadLetters();
  }

  private String effect(Job job) {
    effects++;
    return "EFFECTED";
  }
}

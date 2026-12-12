package com.codivora.education.hldp.scheduler;

import java.util.List;
import java.util.stream.Collectors;

public final class SchedulerDemo {
  private SchedulerDemo() {}

  public static void main(String[] args) {
    dueTimePriorityQueue();
    leaseHeartbeatAndReaper();
    retryBackoffAndDeadLetter();
    dedupExactlyOnceEffect();
    cronReArm();
  }

  private static TaskScheduler newScheduler() {
    return new TaskScheduler(new JobStore(), new ExecutionLog(), new LogicalClock(0), 10);
  }

  private static void dueTimePriorityQueue() {
    System.out.println(
        "=== A. Due-time priority queue: only due jobs dispatch, earliest first ===");
    TaskScheduler scheduler = newScheduler();
    scheduler.submitOneShot("email", "send email", 10, 3);
    scheduler.submitOneShot("report", "daily report", 5, 3);
    scheduler.submitOneShot("backup", "db backup", 20, 3);
    System.out.println(
        "  t=0 dispatch -> " + ids(scheduler.dispatch("w1", 30)) + " (nothing due yet)");
    scheduler.advanceTo(7);
    System.out.println(
        "  t=7 dispatch -> " + ids(scheduler.dispatch("w1", 30)) + " (report due at 5)");
    scheduler.advanceTo(12);
    System.out.println(
        "  t=12 dispatch -> "
            + ids(scheduler.dispatch("w1", 30))
            + " (email due at 10; backup at 20 still waits)\n");
  }

  private static void leaseHeartbeatAndReaper() {
    System.out.println(
        "=== B. Lease + heartbeat + reaper: a crashed worker's job is reclaimed ===");
    TaskScheduler scheduler = newScheduler();
    scheduler.submitOneShot("reindex", "rebuild index", 0, 3);
    Job job = scheduler.dispatch("w1", 30).get(0);
    System.out.println(
        "  t=0 claimed " + job.id() + " by " + job.owner() + " lease_until=" + job.leaseUntil());
    scheduler.advanceTo(20);
    scheduler.heartbeat(job, 30);
    System.out.println(
        "  t=20 heartbeat -> lease_until="
            + job.leaseUntil()
            + " (healthy long job slides deadline)");
    scheduler.advanceTo(40);
    System.out.println(
        "  t=40 reap -> " + ids(scheduler.reap()) + " (lease still valid, nothing reclaimed)");
    scheduler.advanceTo(55);
    System.out.println(
        "  worker crashes (heartbeats stop); t=55 reap -> "
            + ids(scheduler.reap())
            + " (lease expired -> back to PENDING)");
    System.out.println(
        "  t=55 re-dispatch -> "
            + ids(scheduler.dispatch("w2", 30))
            + " to w2 (at-least-once: nothing lost)\n");
  }

  private static void retryBackoffAndDeadLetter() {
    System.out.println("=== C. Retry with exponential backoff, then dead-letter ===");
    TaskScheduler scheduler = newScheduler();
    scheduler.submitOneShot("charge", "charge card", 0, 3);
    fireAndFail(scheduler, 0);
    fireAndFail(scheduler, 10);
    fireAndFail(scheduler, 30);
    System.out.println(
        "  dead-letter queue -> "
            + scheduler.deadLetters().stream().map(Job::id).collect(Collectors.joining(", "))
            + " (poison job leaves the loop + alerts)\n");
  }

  private static void fireAndFail(TaskScheduler scheduler, long second) {
    scheduler.advanceTo(second);
    List<Job> claimed = scheduler.dispatch("w1", 30);
    if (claimed.isEmpty()) {
      return;
    }
    Job job = claimed.get(0);
    scheduler.reportFailure(job);
    String outcome =
        job.state() == JobState.DEAD_LETTER
            ? "attempt " + job.attempts() + " failed -> DEAD_LETTER"
            : "attempt " + job.attempts() + " failed -> retry at t=" + job.nextRun();
    System.out.println("  t=" + second + " " + outcome);
  }

  private static void dedupExactlyOnceEffect() {
    System.out.println("=== D. Dedup: at-least-once delivery, exactly-once EFFECT ===");
    TaskScheduler scheduler = newScheduler();
    scheduler.submitOneShot("welcome", "send welcome email", 0, 3);
    Job first = scheduler.dispatch("w1", 20).get(0);
    System.out.println(
        "  w1 deliver("
            + first.idempotencyKey()
            + ") -> "
            + scheduler.deliver(first)
            + "  effects="
            + scheduler.effects()
            + " (then w1 crashes before ack)");
    scheduler.advanceTo(25);
    scheduler.reap();
    Job second = scheduler.dispatch("w2", 20).get(0);
    System.out.println(
        "  reaper re-delivers same firing; w2 deliver("
            + second.idempotencyKey()
            + ") -> "
            + scheduler.deliver(second)
            + "  effects="
            + scheduler.effects());
    scheduler.ack(second);
    System.out.println(
        "  delivered twice, effect happened exactly once (dedup key = job_id@run_time)\n");
  }

  private static void cronReArm() {
    System.out.println("=== E. Cron re-arm: a recurring job reschedules itself (period=60) ===");
    TaskScheduler scheduler = newScheduler();
    scheduler.submitRecurring("nightly", "rollup", 0, 60);
    Job run1 = scheduler.dispatch("w1", 30).get(0);
    System.out.println("  t=0 fire " + run1.idempotencyKey() + " -> " + scheduler.deliver(run1));
    scheduler.ack(run1);
    System.out.println(
        "  t=0 dispatch again -> "
            + ids(scheduler.dispatch("w1", 30))
            + " (next fire re-armed to t=60)");
    scheduler.advanceTo(60);
    Job run2 = scheduler.dispatch("w1", 30).get(0);
    System.out.println(
        "  t=60 fire "
            + run2.idempotencyKey()
            + " -> "
            + scheduler.deliver(run2)
            + "  effects="
            + scheduler.effects()
            + " (fresh idem key per firing)");
  }

  private static String ids(List<Job> jobs) {
    return jobs.isEmpty()
        ? "[]"
        : jobs.stream().map(Job::id).collect(Collectors.joining(", ", "[", "]"));
  }
}

package com.codivora.education.hldp.scheduler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

final class JobStore {
  private final Map<String, Job> jobs = new LinkedHashMap<>();
  private final PriorityQueue<Job> dueIndex =
      new PriorityQueue<>(Comparator.comparingLong(Job::nextRun).thenComparing(Job::id));
  private final List<Job> deadLetters = new ArrayList<>();

  void submit(Job job) {
    job.setState(JobState.PENDING);
    jobs.put(job.id(), job);
    dueIndex.add(job);
  }

  synchronized List<Job> claimDue(long now, String owner, long leaseSeconds, int batch) {
    List<Job> claimed = new ArrayList<>();
    while (claimed.size() < batch && dueIndex.peek() != null && dueIndex.peek().nextRun() <= now) {
      Job job = dueIndex.poll();
      job.setState(JobState.CLAIMED);
      job.setOwner(owner);
      job.setScheduledRunTime(job.nextRun());
      job.setLeaseUntil(now + leaseSeconds);
      claimed.add(job);
    }
    return claimed;
  }

  void heartbeat(Job job, long now, long leaseSeconds) {
    if (job.state() == JobState.CLAIMED) {
      job.setLeaseUntil(now + leaseSeconds);
    }
  }

  void complete(Job job) {
    if (job.recurring()) {
      job.resetAttempts();
      job.setOwner(null);
      job.setNextRun(job.scheduledRunTime() + job.periodSeconds());
      job.setState(JobState.PENDING);
      dueIndex.add(job);
    } else {
      job.setState(JobState.DONE);
      job.setOwner(null);
    }
  }

  void fail(Job job, long now, long backoffBaseSeconds) {
    job.incrementAttempts();
    job.setOwner(null);
    if (job.attempts() >= job.maxAttempts()) {
      job.setState(JobState.DEAD_LETTER);
      deadLetters.add(job);
      return;
    }
    long delay = backoffBaseSeconds * (1L << (job.attempts() - 1));
    job.setNextRun(now + delay);
    job.setState(JobState.PENDING);
    dueIndex.add(job);
  }

  synchronized List<Job> reapExpiredLeases(long now) {
    List<Job> reclaimed =
        jobs.values().stream()
            .filter(job -> job.state() == JobState.CLAIMED && job.leaseUntil() < now)
            .toList();
    reclaimed.forEach(
        job -> {
          job.setState(JobState.PENDING);
          job.setOwner(null);
          dueIndex.add(job);
        });
    return reclaimed;
  }

  List<Job> deadLetters() {
    return List.copyOf(deadLetters);
  }
}

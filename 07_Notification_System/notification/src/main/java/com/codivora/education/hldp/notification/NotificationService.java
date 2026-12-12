package com.codivora.education.hldp.notification;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

final class NotificationService {
  private static final int MAX_ATTEMPTS = 3;

  private final ProviderRegistry registry;
  private final DedupStore dedup;
  private final RateLimiter rateLimiter;
  private final BackoffPolicy backoff;
  private final Map<Priority, Deque<Notification>> lanes =
      Stream.of(Priority.values())
          .collect(Collectors.toMap(priority -> priority, priority -> new ArrayDeque<>()));
  private final List<Notification> deadLetters = new ArrayList<>();

  NotificationService(
      ProviderRegistry registry, DedupStore dedup, RateLimiter rateLimiter, BackoffPolicy backoff) {
    this.registry = registry;
    this.dedup = dedup;
    this.rateLimiter = rateLimiter;
    this.backoff = backoff;
  }

  void submit(Notification notification) {
    if (!dedup.firstSeen(notification.idempotencyKey())) {
      System.out.println(
          "    [dedup L1] duplicate "
              + notification.type()
              + " for "
              + notification.userId()
              + " dropped (key "
              + notification.shortKey()
              + ")");
      return;
    }
    if (!rateLimiter.tryConsume(
        notification.userId(), notification.channel(), notification.priority())) {
      System.out.println(
          "    [rate-limit] "
              + notification.type()
              + " "
              + notification.channel()
              + " to "
              + notification.userId()
              + " over cap -> deferred/digested");
      return;
    }
    lanes.get(notification.priority()).add(notification);
    System.out.println(
        "    [ingest] "
            + notification.type()
            + " "
            + notification.channel()
            + " -> lane "
            + notification.priority());
  }

  void drain() {
    Stream.of(Priority.values())
        .forEach(
            priority -> {
              Deque<Notification> lane = lanes.get(priority);
              while (!lane.isEmpty()) {
                deliver(lane.poll());
              }
            });
  }

  private void deliver(Notification notification) {
    String key = notification.idempotencyKey();
    if (dedup.state(key) == SendState.DELIVERED) {
      System.out.println(
          "    [dedup L3] " + notification.type() + " already DELIVERED -> verify, NOT resend");
      return;
    }
    dedup.mark(key, SendState.ATTEMPTED);
    ChannelProvider provider = registry.get(notification.channel());
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      ProviderResponse response = provider.send(notification);
      Classification classification = Classification.of(response.code());
      if (classification == Classification.DELIVERED) {
        dedup.mark(key, SendState.DELIVERED);
        System.out.println(
            "    ["
                + priorityTag(notification)
                + "] "
                + notification.type()
                + " via "
                + provider.name()
                + " -> DELIVERED (attempt "
                + attempt
                + ")");
        return;
      }
      if (classification == Classification.PERMANENT) {
        dedup.mark(key, SendState.FAILED);
        System.out.println(
            "    [drop] "
                + notification.type()
                + " via "
                + provider.name()
                + " -> "
                + response.code()
                + " "
                + response.message()
                + " (4xx, never retry)");
        return;
      }
      if (attempt < MAX_ATTEMPTS) {
        System.out.println(
            "    [retry] "
                + notification.type()
                + " via "
                + provider.name()
                + " -> "
                + response.code()
                + " retryable, backoff "
                + backoff.delaySeconds(attempt)
                + "s");
      }
    }
    dedup.mark(key, SendState.FAILED);
    deadLetters.add(notification);
    System.out.println(
        "    [DLQ] "
            + notification.type()
            + " exhausted "
            + MAX_ATTEMPTS
            + " attempts -> dead-letter + page");
  }

  void redeliver(Notification notification) {
    deliver(notification);
  }

  List<Notification> deadLetters() {
    return List.copyOf(deadLetters);
  }

  private static String priorityTag(Notification notification) {
    return notification.priority() == Priority.P0_TRANSACTIONAL ? "P0" : "send";
  }
}

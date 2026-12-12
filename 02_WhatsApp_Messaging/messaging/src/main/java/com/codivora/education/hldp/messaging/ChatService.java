package com.codivora.education.hldp.messaging;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

final class ChatService {
  private final SessionRegistry registry;
  private final MessageStore store;
  private final Map<String, ReceiptTracker> trackers = new LinkedHashMap<>();

  ChatService(SessionRegistry registry, MessageStore store) {
    this.registry = registry;
    this.store = store;
  }

  Optional<Message> send(
      String id, String conversationId, String sender, List<String> recipients, String text) {
    Optional<Message> accepted = store.accept(id, conversationId, sender, recipients, text);
    if (accepted.isEmpty()) {
      System.out.println(
          "    [dedup] id=" + id + " already accepted -> retry collapsed, no duplicate");
      return accepted;
    }
    Message message = accepted.get();
    System.out.println(
        "    [persist-then-ack] stored '"
            + text
            + "' seq="
            + message.seq()
            + " -> "
            + ReceiptState.SENT.label()
            + " to "
            + sender);
    ReceiptTracker tracker = new ReceiptTracker();
    recipients.forEach(tracker::register);
    trackers.put(id, tracker);
    recipients.forEach(recipient -> route(message, recipient, tracker));
    return accepted;
  }

  void reconnect(String user, String gateway) {
    registry.connect(user, gateway);
    List<Message> pending = store.drainUndelivered(user);
    System.out.println(
        "    [reconnect] "
            + user
            + " on "
            + gateway
            + " -> checkpoint-diff drains "
            + pending.size()
            + " queued msg(s) in seq order:");
    pending.forEach(
        message -> {
          trackerFor(message).ifPresent(tracker -> tracker.advance(user, ReceiptState.DELIVERED));
          System.out.println(
              "      seq="
                  + message.seq()
                  + " '"
                  + message.text()
                  + "' -> "
                  + ReceiptState.DELIVERED.label());
        });
  }

  void markRead(String messageId, String reader) {
    Optional.ofNullable(trackers.get(messageId))
        .filter(tracker -> tracker.advance(reader, ReceiptState.READ))
        .ifPresent(
            tracker ->
                System.out.println(
                    "    [read] " + reader + " opened chat -> " + ReceiptState.READ.label()));
  }

  void typingIndicator(String sender, String recipient) {
    boolean online = registry.isOnline(recipient);
    System.out.println(
        "    [typing] "
            + sender
            + "->"
            + recipient
            + " at-most-once: "
            + (online ? "pushed (loss would be harmless)" : "dropped (offline, never queued)"));
  }

  String receiptSummary(String messageId) {
    return Optional.ofNullable(trackers.get(messageId))
        .map(ReceiptTracker::summary)
        .orElse("<unknown>");
  }

  private void route(Message message, String recipient, ReceiptTracker tracker) {
    registry
        .gatewayOf(recipient)
        .ifPresentOrElse(
            gateway -> {
              store.markDelivered(recipient, message.id());
              tracker.advance(recipient, ReceiptState.DELIVERED);
              System.out.println(
                  "    [online] "
                      + recipient
                      + " via "
                      + gateway
                      + " bus -> push -> "
                      + ReceiptState.DELIVERED.label());
            },
            () ->
                System.out.println(
                    "    [offline] queue in "
                        + recipient
                        + " inbox (pending="
                        + store.pendingCount(recipient)
                        + ") + content-free push wake-up"));
  }

  private Optional<ReceiptTracker> trackerFor(Message message) {
    return Optional.ofNullable(trackers.get(message.id()));
  }
}

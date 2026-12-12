package com.codivora.education.hldp.messaging;

import java.util.List;

public final class MessagingDemo {
  private MessagingDemo() {}

  public static void main(String[] args) {
    SessionRegistry registry = new SessionRegistry();
    MessageStore store = new MessageStore();
    ChatService chat = new ChatService(registry, store);

    oneToOneOnline(registry, chat);
    oneToOneOffline(registry, chat);
    idempotentRetry(chat);
    groupFanOut(registry, chat);
    guaranteeTiers(registry, chat);
  }

  private static void oneToOneOnline(SessionRegistry registry, ChatService chat) {
    System.out.println("=== A. 1:1 online: persist-then-ack + receipt state machine ===");
    registry.connect("alice", "gw-7");
    registry.connect("bob", "gw-42");
    chat.send("m1", "alice:bob", "alice", List.of("bob"), "hi");
    chat.markRead("m1", "bob");
    System.out.println("    sender view -> " + chat.receiptSummary("m1"));
  }

  private static void oneToOneOffline(SessionRegistry registry, ChatService chat) {
    System.out.println("\n=== B. 1:1 offline: inbox queueing + checkpoint-diff sync ===");
    registry.disconnect("bob");
    System.out.println("    (bob's device dropped its socket)");
    chat.send("m2", "alice:bob", "alice", List.of("bob"), "you there?");
    chat.send("m3", "alice:bob", "alice", List.of("bob"), "ping");
    System.out.println("    sender view before reconnect -> " + chat.receiptSummary("m2"));
    chat.reconnect("bob", "gw-42");
    System.out.println("    sender view after reconnect  -> " + chat.receiptSummary("m2"));
  }

  private static void idempotentRetry(ChatService chat) {
    System.out.println("\n=== C. At-least-once + UUID dedup = exactly-once to the eyes ===");
    System.out.println("    (network hiccup: alice's client retries the SAME message id)");
    chat.send("m4", "alice:bob", "alice", List.of("bob"), "same-uuid");
    chat.send("m4", "alice:bob", "alice", List.of("bob"), "same-uuid");
  }

  private static void groupFanOut(SessionRegistry registry, ChatService chat) {
    System.out.println(
        "\n=== D. Group fan-out on write (partial online/offline, send never fails) ===");
    registry.connect("carol", "gw-7");
    registry.connect("dave", "gw-13");
    List<String> group = List.of("bob", "carol", "dave", "erin");
    System.out.println("    members=" + group + " (erin is offline)");
    chat.send("m5", "group:weekend", "alice", group, "who is in for saturday?");
    System.out.println("    sender aggregate -> " + chat.receiptSummary("m5"));
    chat.markRead("m5", "carol");
    chat.reconnect("erin", "gw-99");
    System.out.println("    sender aggregate -> " + chat.receiptSummary("m5"));
  }

  private static void guaranteeTiers(SessionRegistry registry, ChatService chat) {
    System.out.println("\n=== E. Guarantee tiers: messages vs typing indicators ===");
    chat.typingIndicator("alice", "bob");
    registry.disconnect("bob");
    chat.typingIndicator("alice", "bob");
    System.out.println(
        "    messages are at-least-once (durable); typing is at-most-once (ephemeral)");
  }
}

package com.codivora.education.hldp.notification;

import java.util.stream.Stream;

public final class NotificationDemo {
  private NotificationDemo() {}

  public static void main(String[] args) {
    strategyRegistry();
    dedupAndMarkBeforeSend();
    priorityLanes();
    retryClassifyDlq();
    perUserRateLimit();
  }

  private static void strategyRegistry() {
    System.out.println("=== A. Strategy/adapter providers behind one interface ===");
    ProviderRegistry registry = new ProviderRegistry();
    registry.register(new SimulatedProvider(Channel.PUSH, "APNs/FCM"));
    registry.register(new SimulatedProvider(Channel.EMAIL, "SES"));
    registry.register(new SimulatedProvider(Channel.SMS, "Twilio"));
    System.out.println("    registered: " + registry.describe());
    registry.register(new SimulatedProvider(Channel.WHATSAPP, "Meta Cloud API"));
    System.out.println("    + WhatsApp: " + registry.describe());
    System.out.println("    -> new channel = new adapter + registry entry, zero worker changes");
  }

  private static void dedupAndMarkBeforeSend() {
    System.out.println("\n=== B. Three-layer dedup: idempotency key + mark-before-send ===");
    NotificationService service =
        service(registryOf(new SimulatedProvider(Channel.EMAIL, "SES")), 100);
    Notification order =
        note("e1", "ev-99", "u1", Channel.EMAIL, "OrderShipped", Priority.P1_PRODUCT);
    service.submit(order);
    service.submit(
        note("e1-retry", "ev-99", "u1", Channel.EMAIL, "OrderShipped", Priority.P1_PRODUCT));
    service.drain();
    System.out.println("    (provider succeeded but the response was lost -> queue redelivers)");
    service.redeliver(order);
  }

  private static void priorityLanes() {
    System.out.println("\n=== C. Priority lanes: an OTP cuts ahead of a marketing blast ===");
    NotificationService service =
        service(registryOf(new SimulatedProvider(Channel.PUSH, "APNs/FCM")), 100);
    service.submit(note("m1", "evm1", "u1", Channel.PUSH, "PROMO", Priority.P2_MARKETING));
    service.submit(note("m2", "evm2", "u2", Channel.PUSH, "PROMO", Priority.P2_MARKETING));
    service.submit(note("m3", "evm3", "u3", Channel.PUSH, "PROMO", Priority.P2_MARKETING));
    service.submit(note("o1", "evo1", "u1", Channel.PUSH, "OTP", Priority.P0_TRANSACTIONAL));
    System.out.println("    draining (P0 lane first, even though the OTP arrived last):");
    service.drain();
  }

  private static void retryClassifyDlq() {
    System.out.println("\n=== D. Retry + backoff + failure classification + DLQ ===");
    ProviderRegistry registry =
        registryOf(
            new SimulatedProvider(Channel.EMAIL, "SES").transientFailures("e-promo", 2),
            new SimulatedProvider(Channel.PUSH, "APNs/FCM").deadRecipient("u-dead"),
            new SimulatedProvider(Channel.SMS, "Twilio").alwaysFail("s-fail"));
    NotificationService service = service(registry, 100);
    service.submit(note("e-promo", "eve", "u5", Channel.EMAIL, "PROMO", Priority.P2_MARKETING));
    service.submit(note("od", "evd", "u-dead", Channel.PUSH, "OTP", Priority.P0_TRANSACTIONAL));
    service.submit(note("s-fail", "evs", "u6", Channel.SMS, "PROMO", Priority.P2_MARKETING));
    service.drain();
    System.out.println("    dead-letter queue size = " + service.deadLetters().size());
  }

  private static void perUserRateLimit() {
    System.out.println("\n=== E. Per-user rate limit (transactional bypasses the cap) ===");
    NotificationService service =
        service(registryOf(new SimulatedProvider(Channel.SMS, "Twilio")), 2);
    Stream.of("evr1", "evr2", "evr3")
        .forEach(
            eventId ->
                service.submit(
                    note(
                        "r-" + eventId,
                        eventId,
                        "u9",
                        Channel.SMS,
                        "PROMO",
                        Priority.P2_MARKETING)));
    service.submit(note("r-otp", "evr4", "u9", Channel.SMS, "OTP", Priority.P0_TRANSACTIONAL));
    service.drain();
  }

  private static Notification note(
      String id, String eventId, String user, Channel channel, String type, Priority priority) {
    return new Notification(id, eventId, user, channel, type, priority, type + " body");
  }

  private static ProviderRegistry registryOf(SimulatedProvider... providers) {
    ProviderRegistry registry = new ProviderRegistry();
    Stream.of(providers).forEach(registry::register);
    return registry;
  }

  private static NotificationService service(ProviderRegistry registry, int marketingCap) {
    return new NotificationService(
        registry, new DedupStore(), new RateLimiter(marketingCap), new BackoffPolicy(5, 42));
  }
}

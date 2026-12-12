package com.codivora.education.hldp.payment;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

final class IdempotencyStore {
  private final Map<String, PaymentResult> results = new ConcurrentHashMap<>();

  PaymentResult execute(String key, Supplier<PaymentResult> firstAttempt) {
    return results.computeIfAbsent(key, ignored -> firstAttempt.get());
  }

  boolean seen(String key) {
    return results.containsKey(key);
  }
}

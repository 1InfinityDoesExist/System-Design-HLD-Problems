package com.codivora.education.hldp.messaging;

import java.util.LinkedHashMap;
import java.util.Map;

final class ReceiptTracker {
  private final Map<String, ReceiptState> byRecipient = new LinkedHashMap<>();

  void register(String recipient) {
    byRecipient.put(recipient, ReceiptState.SENT);
  }

  boolean advance(String recipient, ReceiptState next) {
    ReceiptState current = byRecipient.get(recipient);
    if (current == null || !current.isBefore(next)) {
      return false;
    }
    byRecipient.put(recipient, next);
    return true;
  }

  String summary() {
    long total = byRecipient.size();
    long delivered =
        byRecipient.values().stream().filter(state -> state != ReceiptState.SENT).count();
    long read = byRecipient.values().stream().filter(state -> state == ReceiptState.READ).count();
    return "delivered " + delivered + "/" + total + ", read " + read + "/" + total;
  }

  Map<String, ReceiptState> view() {
    return Map.copyOf(byRecipient);
  }
}

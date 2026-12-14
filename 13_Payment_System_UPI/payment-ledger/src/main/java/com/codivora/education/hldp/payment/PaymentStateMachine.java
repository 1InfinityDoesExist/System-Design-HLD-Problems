package com.codivora.education.hldp.payment;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

final class PaymentStateMachine {
  private static final Map<PaymentState, Set<PaymentState>> ALLOWED = allowed();

  private PaymentStateMachine() {}

  static void checkTransition(PaymentState from, PaymentState to) {
    if (!ALLOWED.getOrDefault(from, Set.of()).contains(to)) {
      throw new IllegalStateException("illegal transition " + from + " -> " + to);
    }
  }

  private static Map<PaymentState, Set<PaymentState>> allowed() {
    Map<PaymentState, Set<PaymentState>> table = new EnumMap<>(PaymentState.class);
    table.put(PaymentState.INITIATED, Set.of(PaymentState.AUTHORIZED, PaymentState.FAILED));
    table.put(PaymentState.AUTHORIZED, Set.of(PaymentState.CAPTURED, PaymentState.FAILED));
    table.put(
        PaymentState.CAPTURED, Set.of(PaymentState.SETTLED, PaymentState.REVERSAL_PENDING));
    table.put(PaymentState.REVERSAL_PENDING, Set.of(PaymentState.REVERSED));
    table.put(PaymentState.SETTLED, Set.of(PaymentState.REFUNDED));
    table.put(PaymentState.REVERSED, Set.of());
    table.put(PaymentState.FAILED, Set.of());
    table.put(PaymentState.REFUNDED, Set.of());
    return table;
  }
}

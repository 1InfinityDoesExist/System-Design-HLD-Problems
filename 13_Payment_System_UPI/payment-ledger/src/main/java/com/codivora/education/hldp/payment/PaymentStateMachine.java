package com.codivora.education.hldp.payment;

import java.util.Map;
import java.util.Set;

final class PaymentStateMachine {
  private static final Map<PaymentState, Set<PaymentState>> ALLOWED =
      Map.of(
          PaymentState.INITIATED, Set.of(PaymentState.AUTHORIZED, PaymentState.FAILED),
          PaymentState.AUTHORIZED, Set.of(PaymentState.CAPTURED, PaymentState.FAILED),
          PaymentState.CAPTURED, Set.of(PaymentState.SETTLED, PaymentState.REVERSAL_PENDING),
          PaymentState.REVERSAL_PENDING, Set.of(PaymentState.REVERSED),
          PaymentState.SETTLED, Set.of(PaymentState.REFUNDED),
          PaymentState.REVERSED, Set.of(),
          PaymentState.FAILED, Set.of(),
          PaymentState.REFUNDED, Set.of());

  private PaymentStateMachine() {}

  static void checkTransition(PaymentState from, PaymentState to) {
    if (!ALLOWED.getOrDefault(from, Set.of()).contains(to)) {
      throw new IllegalStateException("illegal transition " + from + " -> " + to);
    }
  }
}

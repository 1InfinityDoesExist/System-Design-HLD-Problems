package com.codivora.education.hldp.payment;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

final class BeneficiaryBank {
  private record ScriptedOutcome(CreditAck ack, boolean posted) {}

  private final Deque<ScriptedOutcome> script = new ArrayDeque<>();
  private final Map<String, Boolean> postedByTxn = new HashMap<>();

  void willRespond(CreditAck ack, boolean posted) {
    script.add(new ScriptedOutcome(ack, posted));
  }

  CreditAck credit(String txnId, String account, BigDecimal amount) {
    ScriptedOutcome outcome = script.poll();
    if (outcome == null) {
      throw new IllegalStateException("no scripted bank outcome for " + txnId);
    }
    postedByTxn.put(txnId, outcome.posted());
    return outcome.ack();
  }

  boolean wasActuallyCredited(String txnId) {
    return postedByTxn.getOrDefault(txnId, false);
  }
}

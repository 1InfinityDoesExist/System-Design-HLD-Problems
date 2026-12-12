package com.codivora.education.hldp.payment;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

final class Payment {
  private final String txnId;
  private final String idempotencyKey;
  private final String payer;
  private final String payee;
  private final BigDecimal amount;
  private final List<PaymentState> history = new ArrayList<>();
  private PaymentState state;
  private Long debitEntrySeq;

  Payment(String txnId, String idempotencyKey, String payer, String payee, BigDecimal amount) {
    this.txnId = txnId;
    this.idempotencyKey = idempotencyKey;
    this.payer = payer;
    this.payee = payee;
    this.amount = amount;
    this.state = PaymentState.INITIATED;
    history.add(PaymentState.INITIATED);
  }

  void transitionTo(PaymentState next) {
    PaymentStateMachine.checkTransition(state, next);
    state = next;
    history.add(next);
  }

  String txnId() {
    return txnId;
  }

  String idempotencyKey() {
    return idempotencyKey;
  }

  String payer() {
    return payer;
  }

  String payee() {
    return payee;
  }

  BigDecimal amount() {
    return amount;
  }

  PaymentState state() {
    return state;
  }

  List<PaymentState> history() {
    return List.copyOf(history);
  }

  Long debitEntrySeq() {
    return debitEntrySeq;
  }

  void rememberDebitEntry(long seq) {
    this.debitEntrySeq = seq;
  }
}

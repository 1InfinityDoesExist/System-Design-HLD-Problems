package com.codivora.education.hldp.payment;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;

final class PaymentService {
  private static final String FUNDING = "external:funding";
  private static final String SUSPENSE = "clearing:suspense";

  private final Ledger ledger;
  private final IdempotencyStore idempotency;
  private final BeneficiaryBank bank;
  private final Map<String, Payment> payments = new ConcurrentHashMap<>();
  private final AtomicLong txnCounter = new AtomicLong(1);
  private final Map<CreditAck, Function<Payment, PaymentResult>> creditOutcomes =
      new EnumMap<>(CreditAck.class);

  PaymentService(Ledger ledger, IdempotencyStore idempotency, BeneficiaryBank bank) {
    this.ledger = ledger;
    this.idempotency = idempotency;
    this.bank = bank;
    creditOutcomes.put(
        CreditAck.SUCCESS,
        payment -> {
          completeCredit(payment);
          return result(payment, "debit then credit both committed");
        });
    creditOutcomes.put(
        CreditAck.FAILED,
        payment -> {
          reverseDebit(payment, "reversal (credit failed)");
          return result(payment, "credit failed -> compensating reversal");
        });
    creditOutcomes.put(
        CreditAck.TIMEOUT,
        payment ->
            result(
                payment,
                "credit TIMED OUT -> pending; verify before reversing (never blind-reverse)"));
  }

  void seedAccount(String account, BigDecimal amount) {
    ledger.postDouble("seed-" + account, FUNDING, account, amount, "opening deposit", null);
  }

  PaymentResult pay(String idempotencyKey, String payer, String payee, BigDecimal amount) {
    return idempotency.execute(idempotencyKey, () -> doPay(idempotencyKey, payer, payee, amount));
  }

  PaymentResult reconcile(String txnId) {
    Payment payment = payments.get(txnId);
    if (payment == null || payment.state() != PaymentState.CAPTURED) {
      return resultOf(payment);
    }
    if (bank.wasActuallyCredited(txnId)) {
      completeCredit(payment);
      return result(
          payment, "reconciled: bank had credited -> settled (blind reversal would double-pay)");
    }
    reverseDebit(payment, "reversal (reconciled: bank never credited)");
    return result(payment, "reconciled: bank never credited -> reversed");
  }

  PaymentResult refund(String txnId) {
    Payment payment = payments.get(txnId);
    if (payment == null || payment.state() != PaymentState.SETTLED) {
      throw new IllegalStateException("only a settled payment can be refunded");
    }
    ledger.postDouble(
        txnId,
        payment.payee(),
        payment.payer(),
        payment.amount(),
        "refund of " + txnId,
        payment.debitEntrySeq());
    payment.transitionTo(PaymentState.REFUNDED);
    return result(payment, "refunded (a new referencing entry, never a mutation)");
  }

  Optional<Payment> payment(String txnId) {
    return Optional.ofNullable(payments.get(txnId));
  }

  private PaymentResult doPay(String key, String payer, String payee, BigDecimal amount) {
    String txnId = "txn-" + txnCounter.getAndIncrement();
    Payment payment = new Payment(txnId, key, payer, payee, amount);
    payments.put(txnId, payment);

    if (ledger.balanceOf(payer).compareTo(amount) < 0) {
      payment.transitionTo(PaymentState.FAILED);
      return result(payment, "insufficient funds (conditional debit refused, no ledger impact)");
    }

    payment.transitionTo(PaymentState.AUTHORIZED);
    long debitSeq = ledger.postDouble(txnId, payer, SUSPENSE, amount, "debit leg " + txnId, null);
    payment.rememberDebitEntry(debitSeq);
    payment.transitionTo(PaymentState.CAPTURED);

    return creditOutcomes.get(bank.credit(txnId, payee, amount)).apply(payment);
  }

  private void completeCredit(Payment payment) {
    ledger.postDouble(
        payment.txnId(),
        SUSPENSE,
        payment.payee(),
        payment.amount(),
        "credit leg " + payment.txnId(),
        null);
    payment.transitionTo(PaymentState.SETTLED);
  }

  private void reverseDebit(Payment payment, String memo) {
    ledger.postDouble(
        payment.txnId(),
        SUSPENSE,
        payment.payer(),
        payment.amount(),
        memo,
        payment.debitEntrySeq());
    payment.transitionTo(PaymentState.REVERSAL_PENDING);
    payment.transitionTo(PaymentState.REVERSED);
  }

  private PaymentResult result(Payment payment, String message) {
    return new PaymentResult(payment.txnId(), payment.state(), message);
  }

  private PaymentResult resultOf(Payment payment) {
    return new PaymentResult(payment.txnId(), payment.state(), "no reconciliation needed");
  }
}

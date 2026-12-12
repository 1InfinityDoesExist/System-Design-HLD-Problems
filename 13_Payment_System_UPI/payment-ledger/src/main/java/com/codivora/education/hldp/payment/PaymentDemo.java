package com.codivora.education.hldp.payment;

import java.math.BigDecimal;
import java.util.stream.Collectors;

public final class PaymentDemo {
  private PaymentDemo() {}

  private static final String ALICE = "alice@bank";
  private static final String BOB = "bob@bank";

  public static void main(String[] args) {
    Ledger ledger = new Ledger();
    IdempotencyStore idempotency = new IdempotencyStore();
    BeneficiaryBank bank = new BeneficiaryBank();
    PaymentService service = new PaymentService(ledger, idempotency, bank);
    service.seedAccount(ALICE, bd("1000"));

    bank.willRespond(CreditAck.SUCCESS, true);
    String settledTxn = idempotency(service, ledger, idempotency);
    doubleEntryLedger(service, ledger, settledTxn);
    compensation(service, ledger, bank);
    timeoutIsNotFailure(service, ledger, bank);
    insufficientFunds(service, ledger);
    refund(service, ledger, settledTxn);
  }

  private static String idempotency(
      PaymentService service, Ledger ledger, IdempotencyStore idempotency) {
    System.out.println(
        "=== A. Idempotency: client key + unique insert -> a retry charges ONCE ===");
    String key = "client-key-A1";
    PaymentResult first = service.pay(key, ALICE, BOB, bd("200"));
    int sizeAfterFirst = ledger.size();
    PaymentResult retry = service.pay(key, ALICE, BOB, bd("200"));
    System.out.println("  first attempt -> " + first.txnId() + " " + first.state());
    System.out.println(
        "  retry SAME key -> "
            + retry.txnId()
            + " "
            + retry.state()
            + "   (same txn, key already recorded="
            + idempotency.seen(key)
            + ")");
    System.out.println(
        "  ledger entries after first="
            + sizeAfterFirst
            + " after retry="
            + ledger.size()
            + "  (no second charge)");
    System.out.println("  " + balances(ledger) + "\n");
    return first.txnId();
  }

  private static void doubleEntryLedger(PaymentService service, Ledger ledger, String txnId) {
    System.out.println("=== B. Double-entry, append-only ledger: every txn sums to zero ===");
    ledger
        .entriesForTxn(txnId)
        .forEach(
            entry ->
                System.out.println(
                    "  #"
                        + entry.seq()
                        + " "
                        + entry.account()
                        + " "
                        + entry.amount().toPlainString()
                        + "  ("
                        + entry.memo()
                        + ")"));
    System.out.println(
        "  "
            + balances(ledger)
            + "   total="
            + ledger.totalBalance().toPlainString()
            + " (live sum-to-zero invariant)");
    try {
      service.payment(txnId).orElseThrow().transitionTo(PaymentState.CAPTURED);
    } catch (IllegalStateException e) {
      System.out.println("  state machine rejects a backward transition: " + e.getMessage());
    }
    System.out.println();
  }

  private static void compensation(PaymentService service, Ledger ledger, BeneficiaryBank bank) {
    System.out.println("=== C. Debited but not credited: saga compensation (credit FAILED) ===");
    bank.willRespond(CreditAck.FAILED, false);
    PaymentResult result = service.pay("client-key-C1", ALICE, BOB, bd("300"));
    Payment payment = service.payment(result.txnId()).orElseThrow();
    System.out.println("  " + result.txnId() + " -> " + result.message());
    System.out.println(
        "  lifecycle: "
            + payment.history().stream().map(Enum::name).collect(Collectors.joining(" -> ")));
    System.out.println("  ledger shows the debit AND its reversal (audit survives): ");
    ledger
        .entriesForTxn(result.txnId())
        .forEach(
            entry ->
                System.out.println(
                    "    #"
                        + entry.seq()
                        + " "
                        + entry.account()
                        + " "
                        + entry.amount().toPlainString()
                        + "  ("
                        + entry.memo()
                        + ")"));
    System.out.println(
        "  "
            + balances(ledger)
            + "   total="
            + ledger.totalBalance().toPlainString()
            + " (payer made whole, books still balanced)\n");
  }

  private static void timeoutIsNotFailure(
      PaymentService service, Ledger ledger, BeneficiaryBank bank) {
    System.out.println(
        "=== D. Timeout != failure: verify before compensating (reconciliation) ===");
    bank.willRespond(CreditAck.TIMEOUT, true);
    PaymentResult d1 = service.pay("client-key-D1", ALICE, BOB, bd("100"));
    System.out.println(
        "  D1 credit timed out -> " + d1.state() + " (money held in suspense, NOT reversed)");
    PaymentResult r1 = service.reconcile(d1.txnId());
    System.out.println("  reconcile -> " + r1.state() + " : " + r1.message());

    bank.willRespond(CreditAck.TIMEOUT, false);
    PaymentResult d2 = service.pay("client-key-D2", ALICE, BOB, bd("100"));
    System.out.println("  D2 credit timed out -> " + d2.state());
    PaymentResult r2 = service.reconcile(d2.txnId());
    System.out.println("  reconcile -> " + r2.state() + " : " + r2.message());
    System.out.println("  " + balances(ledger) + "\n");
  }

  private static void insufficientFunds(PaymentService service, Ledger ledger) {
    System.out.println(
        "=== E. Conditional debit: insufficient funds is refused, no ledger impact ===");
    int before = ledger.size();
    PaymentResult result = service.pay("client-key-E1", ALICE, BOB, bd("999999"));
    System.out.println("  pay Rs 999999 -> " + result.state() + " : " + result.message());
    System.out.println(
        "  ledger entries before=" + before + " after=" + ledger.size() + " (unchanged)\n");
  }

  private static void refund(PaymentService service, Ledger ledger, String settledTxn) {
    System.out.println("=== F. Refund: a NEW append-only entry referencing the original ===");
    PaymentResult result = service.refund(settledTxn);
    System.out.println(
        "  refund " + settledTxn + " -> " + result.state() + " : " + result.message());
    System.out.println(
        "  " + balances(ledger) + "   total=" + ledger.totalBalance().toPlainString());
  }

  private static String balances(Ledger ledger) {
    return "alice=Rs "
        + ledger.balanceOf(ALICE).toPlainString()
        + " bob=Rs "
        + ledger.balanceOf(BOB).toPlainString();
  }

  private static BigDecimal bd(String value) {
    return new BigDecimal(value);
  }
}

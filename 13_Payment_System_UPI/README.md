# Payment System (UPI-style) — Spring Boot Examples

The exactly-once money-movement machinery, as a runnable plain-Java demo.

## Modules

- `payment-ledger` — **client idempotency keys** (unique insert), an **append-only double-entry
  ledger** that always sums to zero, a forward-only **payment state machine**, and a **saga**
  debit-then-credit with **compensation** + **reconciliation** (timeout ≠ failure). `main()` prints
  the trace.

## Build

```
mvn -q -o compile
```

Then run the demo:

```
java -cp payment-ledger/target/classes com.codivora.education.hldp.payment.PaymentDemo
```

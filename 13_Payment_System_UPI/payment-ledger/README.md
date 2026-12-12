# Payment System (UPI-style) — ledger, idempotency, state machine, saga

In payments, "probably correct" is an incident: a duplicate is money created or destroyed. This demo
models the three stacked defenses that make money movement **exactly-once** — idempotency, a
double-entry ledger, and a saga state machine with compensation + reconciliation.

## What each class does

- **`LedgerEntry` / `Ledger`** — an **append-only, double-entry** ledger. `postDouble` writes two rows
  atomically: a **DEBIT** (negative) on the `from` account and a **CREDIT** (positive) on the `to`
  account, so the whole ledger **always sums to zero** — a live, checkable invariant, not accounting
  tradition. A balance is a *view* (`SUM(entries)`), never the source of truth. Nothing is ever
  updated or deleted; a mistake is corrected by a new reversing entry. Amounts are `BigDecimal`
  (exact — never floats).
- **`PaymentState` / `PaymentStateMachine` / `Payment`** — the durable **lifecycle**:
  `INITIATED → AUTHORIZED → CAPTURED → SETTLED`, with `FAILED`, `REVERSED`, and `REFUNDED` terminal.
  Transitions are **forward-only** — the machine rejects illegal/backward moves (which is also how a
  webhook arriving out-of-order is absorbed). Each `Payment` records its state history.
- **`IdempotencyStore`** — a **client-generated** key mapped through `computeIfAbsent` (a unique
  insert: first arrival runs, duplicates get the *original* result). Client keys are the only correct
  choice — a server key is minted *after* the failure point it is meant to survive.
- **`BeneficiaryBank`** — a scripted external bank whose credit leg can `SUCCESS`, `FAILED`, or
  `TIMEOUT`, and which separately records whether it **actually posted** the credit — the ground
  truth reconciliation queries.
- **`PaymentService`** — orchestrates the **saga**: debit leg first (payer → suspense, committed
  locally), then the credit leg (suspense → payee). No 2PC — banks won't hold a foreign coordinator's
  locks. On credit **failure** it runs a **compensating reversal**; on **timeout** (outcome unknown)
  it leaves the money in suspense and defers to `reconcile`, which verifies with the bank before
  either settling or reversing. A **refund** is a new referencing entry, never a mutation.

## What the demo shows (`PaymentDemo`)

- **A** — a retry with the same client key returns the same txn; the ledger does not grow (charged
  once).
- **B** — the four ledger rows of one payment; balances plus a `total=0` invariant; the state machine
  rejecting `SETTLED → CAPTURED`.
- **C** — "debited but not credited": credit fails, a compensating reversal makes the payer whole, and
  the audit trail keeps **both** the debit and its reversal.
- **D** — **timeout ≠ failure**: one timeout where the bank *had* credited reconciles to `SETTLED`
  (blind-reversing would double-pay); one where it hadn't reconciles to `REVERSED`.
- **E** — a conditional debit refuses an over-balance payment with zero ledger impact.
- **F** — a refund adds a new referencing entry; the books still sum to zero.

Streams-first (balances, filtering, history join); the ledger append is a small synchronized
multi-row write. Zero comments.

## Run

```
mvn -q -o compile
java -cp payment-ledger/target/classes com.codivora.education.hldp.payment.PaymentDemo
```

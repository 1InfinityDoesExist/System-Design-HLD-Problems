# Notification System — core mechanism demo

A runnable, single-`main()` trace of the four failure modes the interview drills: **multi-channel
Strategy providers**, **3-layer dedup** (idempotency + mark-before-send), **priority lanes** (an OTP
never queues behind a marketing blast), and the **retry / backoff / classify / DLQ** failure path —
plus **per-user rate limiting**.

## What each class does

- **`Channel` / `Priority`** — the four channels and the P0/P1/P2 classes. `Priority.bypassesRateLimit`
  encodes "transactional (OTP/fraud) is never suppressed".
- **`Notification`** — the job. `idempotencyKey()` is the deterministic `sha256(eventId | userId |
  channel | type)` — the same producer event always hashes to the same key, which is what makes dedup
  work.
- **`ChannelProvider`** (the Strategy interface) + **`SimulatedProvider`** + **`ProviderRegistry`** —
  every worker depends only on `ChannelProvider.send`. The registry maps a channel to a concrete
  adapter (APNs/FCM, SES, Twilio, …). **Adding WhatsApp is a new adapter + one registry line — zero
  worker changes.** The simulated provider is scriptable (dead recipients → 4xx, transient failures →
  503-then-200, always-fail → DLQ) so the retry paths are deterministic.
- **`ProviderResponse` / `Classification`** — the failure classifier: `2xx → DELIVERED`, `4xx →
  PERMANENT` (drop, never retry), `5xx/429/timeout → RETRYABLE`. Classifying *before* retrying is the
  key insight — retrying a dead token forever is as broken as not retrying a blip.
- **`DedupStore` / `SendState`** — the dedup state machine. `firstSeen` (Layer 1) drops a duplicate
  producer event. The worker marks the key `ATTEMPTED` **before** calling the provider and `DELIVERED`
  after; a redelivery that sees `DELIVERED` **verifies instead of resending** (Layer 3,
  mark-before-send — the classic double-OTP trap).
- **`RateLimiter`** — a per-`(user, channel)` cap; marketing over the cap is deferred/digested while
  transactional bypasses it.
- **`BackoffPolicy`** — exponential backoff `base × 2^(attempt-1) + jitter`; jitter de-synchronizes a
  retry storm.
- **`NotificationService`** — the pipeline: `submit` (idempotency → rate gate → priority lane) and
  `drain` (process **P0 lane first**, then P1, then P2). `deliver` runs the retry loop with
  classification and dead-letters on exhaustion.

## What the demo prints

1. **Strategy registry** — three providers, then WhatsApp added with zero pipeline change.
2. **Dedup** — a duplicated event is dropped at Layer 1; a redelivery of an already-sent message is
   verified, not resent (Layer 3).
3. **Priority lanes** — an OTP submitted *after* a marketing burst is delivered *first*, because P0
   has its own lane.
4. **Retry/DLQ** — a dead-token push is dropped (`400`, no retry); a transient email retries with
   growing backoff and then delivers; an always-failing SMS exhausts its attempts and lands in the
   DLQ.
5. **Rate limit** — a third marketing SMS over the cap is deferred, while an OTP bypasses the cap.

## Run it

```bash
mvn -q -o compile          # or: mvn -q compile   (first run, online)
java -cp notification/target/classes \
  com.codivora.education.hldp.notification.NotificationDemo
```

The program prints its trace and exits.

## Trade-offs covered (from the PDF)

- **At-least-once + dedup = exactly-once effect**; mark-before-send is the trap answer.
- **Isolation, not ordering**, guarantees OTP latency: physically separate lanes and pools.
- **Classify then retry**: 4xx drop vs 5xx/429 backoff-retry → DLQ with alerting.
- **Depend on the abstraction**: a new channel is additive (Strategy/adapter).
- **Digest/rate-cap marketing, never transactional**: protect the transactional path's speed.

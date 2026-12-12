# WhatsApp Messaging — core mechanism demo

A runnable, single-`main()` trace of the machinery interviewers actually probe in "Design WhatsApp":
the **persist-then-ack** durability rule, the **sent → delivered → read** receipt state machine,
**online vs offline** routing, **checkpoint-diff** offline sync, **group fan-out on write**, and
**at-least-once + UUID dedup** for exactly-once-to-the-eyes delivery.

## What each class does

- **`ReceiptState`** — the three-state receipt machine `SENT (✓) → DELIVERED (✓✓) → READ (blue)`.
  Transitions are **monotonic** (`isBefore` gate), so an ack that arrives out of order or is
  duplicated on retry can never move a receipt backward — exactly the robustness the PDF calls for.
- **`Message`** — an immutable record: the client-generated `id` (the **idempotency key**), the
  `conversationId`, `sender`, the server-assigned per-conversation `seq` (device clocks lie, so the
  server owns ordering), and the text.
- **`SessionRegistry`** — `userId → gatewayId`. Presence *is* membership: online means "has an entry".
  This is how a sender finds the recipient's stateful gateway (and, conceptually, the inter-gateway
  bus channel to publish onto).
- **`MessageStore`** — the source of truth. `accept` **dedups by message id** (a retry of the same
  id returns empty — no duplicate, no new seq), assigns the per-conversation `seq`, and fans the
  message into each recipient's per-user inbox. `markDelivered` removes a delivered message; a
  reconnecting device `drainUndelivered`s everything left, in `seq` order.
- **`ReceiptTracker`** — per-message, per-recipient receipt state, with a sender-facing `summary`
  (`delivered x/N, read y/N`) — this is how a group sender aggregates 256 independent read states.
- **`ChatService`** — the orchestrator that ties it together:
  - `send` = **persist-then-ack** (store first, single ✓ to the sender), then route each recipient:
    online → push down the gateway socket → ✓✓; offline → leave in inbox + a content-free push
    wake-up. One send fanning out to N recipients is **fan-out on write**, and a partial split
    (some online, some queued) never fails the send.
  - `reconnect` = **checkpoint-diff sync**: drain the inbox in `seq` order and mark delivered — no
    reliance on individual pushes having survived.
  - `markRead` advances to the blue tick; `typingIndicator` is the **at-most-once** contrast
    (fire-and-forget, never queued — losing it is harmless).

## What the demo prints

1. **1:1 online** — persist-then-ack, then ✓ → ✓✓ → blue for a single recipient.
2. **1:1 offline** — two messages queue in Bob's inbox; on reconnect they drain in `seq` order and
   flip to delivered (sender view goes `0/1` → `1/1`).
3. **Idempotent retry** — the same message id sent twice; the second collapses (dedup), so the
   recipient never sees a duplicate.
4. **Group fan-out on write** — one send to four members: three online deliver instantly, one
   offline is queued; the sender aggregate is `3/4`, then `4/4` after the last member reconnects,
   with per-member read tracked independently.
5. **Guarantee tiers** — a typing indicator is at-most-once (dropped when offline) versus messages
   which are at-least-once and durable.

## Run it

```bash
mvn -q -o compile          # or: mvn -q compile   (first run, online)
java -cp messaging/target/classes \
  com.codivora.education.hldp.messaging.MessagingDemo
```

The program prints its trace and exits.

## Trade-offs covered (from the PDF)

- **Persist-then-ack**: one extra store hop of latency buys "never lose an accepted message".
- **At-least-once + UUID dedup** = the practical meaning of exactly-once; at-most-once only for
  ephemeral signals (typing).
- **Server-assigned per-conversation sequence** for ordering (never client timestamps).
- **Offline = inbox + push-wake + checkpoint-diff** rather than replayed in-memory pushes.
- **Fan-out on write** gives O(1) reads for bounded groups at ×N write cost; the hybrid pull is what
  you'd add for celebrity-scale broadcast targets.
- Stateful gateways + a session registry are the exception to "stateless everything" — the price of
  sub-100ms server push.

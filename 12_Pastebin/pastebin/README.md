# Pastebin — key generation, blob split, TTL expiry, read path

Pastebin is URL-Shortener's sibling with one twist that reshapes storage: values are KB–MB of text,
not 100-byte URLs. So the design **splits metadata (DB) from content (object storage)**, adds
**expiration with teeth**, and keeps the same key-generation and read-heavy machinery. This demo is a
runnable model of exactly those mechanisms.

## What each class does

- **`Base62` / `KeyGenerationService`** — the **KGS pool**: pre-generates unguessable 6-char base62
  keys; a write atomically `next()`s one out. Issued keys leave the pool for good — **never recycled**
  (an old shared link resolving to a stranger's new paste is a privacy bug; the keyspace outlives the
  product). The key names a *row*, not the bytes — so two identical pastes still get distinct keys.
- **`BlobStore`** — the object-storage abstraction: `put` returns a sharded `contentRef`
  (`s3://pastes/Xk/…`), `get`/`delete` by ref. DBs index and point; blob stores hold bytes.
- **`MetadataStore`** — the DB of small rows. `burnIfUnburned` is the **atomic conditional flip**
  (`UPDATE … SET burned=1 WHERE key=? AND burned=0`) that decides the one winning read.
- **`PasteMetadata`** — a paste's row: key, an inline body **or** a `contentRef`, size, `expiresAt`,
  visibility, password hash, and the mutable `burned` tombstone flag.
- **`PasteService`** — the logic:
  - **create**: size-check → mint a key → **small pastes (≤ threshold) inline in the row**, larger
    ones write the **blob FIRST** then the metadata row (blob-first, metadata-last: a link must never
    point at bytes that aren't there yet; a crash leaves only a harmless orphan blob).
  - **read**: load **metadata only** → lazy `expiresAt` check → **410 GONE**; password gate → **403
    before any blob fetch**; burn-after-read atomic flip; then fetch inline/blob content. `404`
    (never existed) vs `410` (existed, intentionally removed) are distinct.
  - **sweepExpired**: batched deletion, **blob before row** so a blob is never orphaned; keys are not
    recycled.

## What the demo shows (`PastebinDemo`)

- **A** — KGS mints unguessable keys; the pool only shrinks (never recycled).
- **B** — an 11-char paste inlines (0 blobs); a 660-char paste lands in the blob store; unknown key is
  `404` vs expired `410`.
- **C** — a 10s-TTL paste reads OK, then `410` by the **lazy check** at +11s (before the sweeper), then
  the sweeper deletes blob-then-row.
- **D** — 8 parallel readers race a burn-after-read paste → exactly **`{OK=1, GONE=7}`** thanks to the
  atomic flip (read-then-delete would let two win).
- **E** — a wrong password returns `403` before the object store is ever touched.

`LogicalClock` makes expiry deterministic without sleeping. Streams-first (minting, sweeping, the
parallel burn race); the only imperative loop is the base62 digit build. Zero comments.

## Run

```
mvn -q -o compile
java -cp pastebin/target/classes com.codivora.education.hldp.pastebin.PastebinDemo
```

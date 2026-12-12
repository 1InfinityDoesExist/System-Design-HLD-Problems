# URL Shortener — core mechanism demo

A runnable, single-`main()` trace of the machinery an interviewer actually probes in
"Design TinyURL/Bitly": turning a unique id into a short code, generating those ids without a
global lock, the hash alternative and its collision cost, the redirect (expand) path with correct
HTTP semantics, and the concurrency bug hidden in custom aliases.

## What each class does

- **`Base62`** — the encoder at the heart of the system. `encode(long)` converts a unique integer
  into a compact string over the 62-symbol alphabet (`0-9a-zA-Z`) by repeatedly taking `id % 62`
  (peel the least-significant base-62 digit) and `id /= 62` (shift right), then reversing. `decode`
  is the inverse via a stream `reduce` (`acc * 62 + digit`). Because each id is unique, each code is
  unique **by construction** — no existence check on the write path. `62^7 ≈ 3.5 trillion`, so 7
  chars outlast the product.
- **`TicketServer` + `AppServer` + `IdRange`** — the distributed unique-id source (range-leasing).
  The ticket server hands each app server a whole block (`[1..100000]`, `[100001..200000]`). Each
  server then mints ids from its own block in memory (`nextId()`), leasing a new block only when the
  current one is exhausted. The only coordinated step happens **once per block**, not once per
  write — that is how uniqueness survives with no per-request lock.
- **`Scrambler`** — the randomization fix. Raw counter ids are sequential, so `sho.rt/1, 2, 3…` are
  trivially scrapeable. `scramble` applies a reversible multiplicative permutation over a 30-bit
  space (Knuth-style, odd multiplier ⇒ bijection), so consecutive ids map to scattered, unguessable
  codes while staying collision-free.
- **`ShortenStrategy`** with **`CounterStrategy`** and **`HashStrategy`** — the two code-generation
  approaches the PDF compares:
  - *Counter+Base62*: collision-free, no read on the write path; only weakness is predictability
    (solved by `Scrambler`).
  - *Hash+truncate*: `SHA-256(longUrl)` truncated to N base62 chars. Same URL ⇒ same code, so it is
    **idempotent (free dedup)**. But two different URLs can truncate to the same code — a real
    collision — so it must check the store and, on a clash with a *different* URL, append a salt and
    re-hash (`resolve` recurses, counting retries). A clash with the *same* URL is just the dedup
    case.
- **`UrlStore`** — the key-value store. `save` is `putIfAbsent` (atomic conditional insert = the
  `INSERT IF NOT EXISTS` the PDF insists on). `expand(code, now)` returns the sealed `ExpandResult`.
- **`ExpandResult`** — sealed `Found | NotFound | Gone`, mapped to `302` / `404` / `410`. The
  `410 Gone` vs `404 Not Found` distinction ("expired" vs "never existed") is the small detail that
  signals seniority.

## The five things the demo prints

1. **Base62** — id ↔ code round-trips and the `62^7` sizing.
2. **Counter + Base62** — range-leasing gives two servers disjoint id blocks; codes are collision-
   free; raw ids are shown to be sequential/guessable; `Scrambler` scatters them.
3. **Hash + truncate** — same URL twice yields the same code (idempotent), then a **forced
   collision** shows the salt-and-rehash retry producing a fresh code.
4. **Expand path** — a live code → `302`, an unknown code → `404`, an expired code → `410`.
5. **Custom-alias race** — 8 threads reserve the same alias at once; the atomic `putIfAbsent` lets
   exactly **one** win (`201`) and the rest get `409` — never a check-then-insert race.

## Run it

```bash
mvn -q -o compile          # or: mvn -q compile   (first run, online)
java -cp urlshortener/target/classes \
  com.codivora.education.hldp.urlshortener.UrlShortenerDemo
```

The program prints its trace and exits.

## Trade-offs covered (straight from the PDF)

- Counter+base62 vs hash: collision-free/check-free vs idempotent-but-collides.
- Distributed ids without a lock: range-leasing (amortized coordination, wasted blocks on crash).
- Sequential codes are scrapeable → scramble/randomize the bits.
- `301` vs `302`: this demo emits `302` (analytics + editable/expirable destination) — the bit.ly
  business choice.
- Redirect edge cases: `410 Gone` (expired) is not `404` (never existed).
- Custom aliases are a read-modify-write that must be a single atomic conditional write.

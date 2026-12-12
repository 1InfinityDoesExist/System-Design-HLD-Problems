# Pastebin — Spring Boot Examples

The storage split and deletion pipeline behind Pastebin, as a runnable plain-Java demo.

## Modules

- `pastebin` — a **KGS** key pool (unguessable, never recycled), a **metadata (DB) / content (blob
  store)** split with small-paste inlining, a **blob-first** write path, the **read path** with 404
  vs 410, **lazy + sweeper** TTL expiry, and **atomic burn-after-read**. `main()` prints the trace.

## Build

```
mvn -q -o compile
```

Then run the demo:

```
java -cp pastebin/target/classes com.codivora.education.hldp.pastebin.PastebinDemo
```

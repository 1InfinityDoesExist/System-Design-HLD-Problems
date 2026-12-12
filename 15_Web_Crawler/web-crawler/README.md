# Web Crawler — BFS frontier, Bloom seen-set, per-host politeness, robots

A crawler is BFS over the web graph — but the graph is adversarial: cycles, mirror content, infinite
URL spaces, and hosts that ban you if you fetch too fast. Every "hard part" is a defense bolted onto
BFS. This demo crawls a small in-memory web and prints the whole loop over a logical clock.

## What each class does

- **`BloomFilter`** — the URL **seen-set**: a bit array + k hashes, `add` sets k bits, `mightContain`
  tests them. It is **skip-biased by construction** — it can wrongly skip a new URL (false positive)
  but can never wrongly re-crawl a seen one (no false negative), exactly the error direction a crawler
  wants. No URLs are stored, so billions fit in a few GB.
- **`UrlNormalizer`** — **canonicalize before you dedup**: lowercase scheme/host, drop the default
  port, drop the `#fragment`, sort query params, strip tracking junk (`utm_*`, session ids), resolve
  dot-segments. `http://NEWS.local/#top` and `http://news.local/` collapse to one key so the seen-set
  actually works.
- **`Robots`** — cached `allow`/`disallow` rules plus a per-host **crawl-delay**. `allowed` gates a
  URL *before* it is ever fetched; `crawlDelay` feeds the politeness timer.
- **`UrlFrontier`** — the Mercator two-level frontier: **back queues** hold one host each
  (politeness), and a per-host `nextAllowed` time acts as the min-heap of ready hosts. `poll(now)`
  picks, among hosts whose timer has elapsed, the one whose head URL has the highest **priority**
  (the front-queue role). Because a host's timer is re-armed to `now + delay` after each fetch, **at
  most one request per host is ever in flight** — no matter how many workers run, it is structurally
  impossible to double-hit a host.
- **`WebGraph`** — the fake internet: `fetch` returns a page's content + links, and synthesizes an
  infinite **spider-trap** calendar (`/cal?month=N → month=N+1`).
- **`WebCrawler`** — the BFS loop and its gates. For each popped URL it fetches, then for every
  discovered link runs the pipeline: **depth cap → per-host budget → robots → Bloom seen-set**, and
  a **content dedup** (same body at a different URL is aliased, links not re-extracted — the SimHash
  idea, exact-hash here).

## What the demo shows (`CrawlerDemo`)

- BFS interleaves hosts; `news.local` (crawl-delay 3) is paced at t = 0, 3, 6, 9 while faster hosts
  fetch in between — one in-flight request per host.
- **URL dedup**: `NEWS.local/#top` and `post1#comments` normalize to already-seen keys → Bloom skip.
- **Content dedup**: `/article?ref=twitter` serves the same body as `/article` → aliased, links
  skipped (URL dedup alone can't catch this).
- **robots**: `shop.local/cart` is dropped before any fetch.
- **Trap defense**: the calendar is stopped by the depth cap at `month=4`.

The crawl loop and the frontier walk stay imperative (that is the BFS kernel); dedup gates, the
ready-host selection, and normalization are Streams-first. Zero comments.

## Run

```
mvn -q -o compile
java -cp web-crawler/target/classes com.codivora.education.hldp.crawler.CrawlerDemo
```

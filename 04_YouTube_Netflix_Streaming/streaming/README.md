# YouTube / Netflix Streaming — core mechanism demo

A runnable, single-`main()` simulation of the **watch path**: the chunk/manifest model, **client-driven
adaptive bitrate (ABR)** reacting to a swinging network, and the **CDN** hit/shield/origin fetch with
request coalescing and push pre-warming.

## What each class does

- **`Rendition`** — one rung of the bitrate ladder (`240p@0.3Mbps` … `4K@16Mbps`).
- **`Manifest`** — the HLS/DASH-style manifest: the ladder (kept sorted by bitrate), the segment
  count, and the segment length (`~4s`, keyframe-aligned). `segmentKey` builds the object key
  `videoId/rendition/segN` that the CDN caches.
- **`AbrSelector`** — the ABR brain, **client-side** as in reality. It keeps an EWMA of measured
  throughput, and `select` picks the **highest** rendition whose bitrate fits under
  `estimate × safetyFactor`. A **buffer guard** blocks an upshift while the buffer is shallow (avoid
  greedy quality jumps) but always allows an immediate **downshift** to dodge a stall. `initial()`
  returns the lowest rung so the **first frame starts fast**.
- **`PlaybackSimulator`** — the playback loop over a per-segment network trace. For each segment it
  computes `downloadSeconds = segmentMegabits / networkMbps`, drains the buffer by that time (a
  **rebuffer/stall** if the buffer runs dry), refills it by one segment's duration, then feeds the
  measured throughput back to the ABR to choose the next segment's quality. The loop mutates buffer,
  current rendition, and stall total together, so it is an imperative kernel by design.
- **`SegmentStat`** — the per-segment record printed as the trace (rendition, network, download time,
  buffer, stall).
- **`CdnEdge`** / **`Cdn`** — the delivery tiers. `nearest` routes a viewer to their city's edge.
  `fetch` walks **edge → origin-shield → origin**, filling caches on the way back, so the first
  viewer pays the origin cost and the next gets a `~10ms` edge hit. `coalesce` collapses N
  simultaneous misses for the same segment into **one** origin fetch (thundering-herd defense);
  `prewarm` is the Netflix-style **push** that pre-positions a known catalog into an edge.

## What the demo prints

1. **Manifest / ladder** — the rendition ladder and the segment keys the player will request.
2. **ABR playback** — a 10-segment session over a network that ramps `1.2 → 20 Mbps`, collapses to
   `0.4 Mbps`, then recovers. The chosen quality climbs `240p → 1080p`, **rebuffers** when the
   network dies mid-segment, **downshifts** to `480p`, then climbs back — with startup latency and
   total rebuffer time reported.
3. **CDN pick** — a cold origin fetch (`170ms`), a warm edge hit (`10ms`), 10 000 concurrent misses
   coalesced into one origin fetch, and a pre-warmed edge serving a hit on the first view.

## Run it

```bash
mvn -q -o compile          # or: mvn -q compile   (first run, online)
java -cp streaming/target/classes \
  com.codivora.education.hldp.streaming.StreamingDemo
```

The program prints its trace and exits.

## Trade-offs covered (from the PDF)

- **ABR is client-driven**: the player, not the server, picks each segment's quality from measured
  bandwidth; keyframe-aligned segments make the switch seamless.
- **Start low** for fast first frame; **adapt down rather than stall** (rebuffering is the metric
  users quit over).
- **CDN is survival, not an optimization**: `~95%` edge hit ratio, origin shield + request
  coalescing keep the origin cold under a viral spike.
- **Push vs pull**: Netflix pre-positions a *known* catalog (Open Connect); YouTube pull-caches an
  *unpredictable* infinite tail.

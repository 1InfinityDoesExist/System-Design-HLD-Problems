# Search Autocomplete — trie with precomputed top-K per node

The latency budget for autocomplete is ~100ms *including the network*, leaving ~10ms server-side —
far too little to rank a prefix's millions of descendants per keystroke. The whole design theme is
**precompute everything; queries only read.** This demo shows the mechanism that makes that possible.

## What each class does

- **`Suggestion`** — a `(term, score)` value.
- **`TrieNode`** — one node: a sorted map of child characters, a flag/term/score if a complete word
  ends here, and its **precomputed `topK` list** — the payload a query returns.
- **`SuggestionTrie`** — the serving structure:
  - `insert` walks the term character-by-character, sharing every common prefix (so `be` is stored
    once and everything below reuses that path).
  - `build` runs the **bubble-up merge** — a post-order sweep where each node's top-K is the merge of
    its children's already-sorted lists (plus its own term), truncated to K. This costs
    `O(terms × K)` **once**; the alternative (DFS-and-rank per keystroke) would repay the whole
    subtree cost on every query. This bubble-up is the pattern's entire trick.
  - `suggest` walks the prefix (`O(prefix length)`) and returns the node's stored list **as-is** — no
    sort, no subtree scan. A missing child returns empty immediately.
- **`DecayRanking`** — "ranked by popularity" is really a **time-decayed frequency**:
  `score = Σ count(day) × e^(−λ · age_in_days)`. A term huge last year but quiet now sinks below one
  climbing this week, with no special trending logic in the batch layer.
- **`AutocompleteService`** — ties serving together:
  - holds a **batch** snapshot trie plus a tiny **trending** trie; `suggest` merges both per query
    (trending scores boosted so a minute-fresh spike can outrank the day-old batch), dedupes by term,
    and truncates to K — the lambda-architecture idea in miniature.
  - `swapBatchSnapshot` is the **atomic snapshot swap**: the old trie serves every read until a single
    `volatile` pointer flip installs the freshly-built one — zero-downtime deploy, instant rollback.

The trie build and the prefix walk are kept imperative (character-by-character pointer work) — the
idiomatic, interview-correct form for this DSA kernel. Everything else (the bubble-up merge, the
query-time merge, decay scoring) is Streams-first. Zero comments.

## What the demo shows (`AutocompleteDemo`)

- **A** — the `best/better/bet/bee/be` tree: `suggest('be')` returns `[best, better, bet]` straight
  from the node, `suggest('z')` is empty in O(prefix).
- **B** — a year-old 100k-hit term decays to ~0 while a 4.5k-hit-this-week term scores ~4120.
- **C** — a trending `earthquake` spike surfaces above the day-old batch for prefix `e`.
- **D** — a nightly rebuild swaps the batch snapshot (version 0 → 1) so `electric` now tops the list;
  the swap is a pointer flip.

## Run

```
mvn -q -o compile
java -cp autocomplete/target/classes \
  com.codivora.education.hldp.autocomplete.AutocompleteDemo
```

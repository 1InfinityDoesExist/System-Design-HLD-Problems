# Search Autocomplete — Spring Boot Examples

The serving structure behind sub-100ms autocomplete, as a runnable plain-Java demo.

## Modules

- `autocomplete` — a **trie** whose every node stores a **precomputed top-K** list (filled by a
  bottom-up **bubble-up merge**), so a query is an `O(prefix + K)` walk-and-read. Adds **time-decayed**
  ranking, a **trending** real-time trie merged per query, and an **atomic snapshot swap**. `main()`
  prints the trace.

## Build

```
mvn -q -o compile
```

Then run the demo:

```
java -cp autocomplete/target/classes \
  com.codivora.education.hldp.autocomplete.AutocompleteDemo
```

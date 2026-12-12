# Real-Time Leaderboard — Spring Boot Examples

The data structure behind a real-time leaderboard, as a runnable plain-Java demo.

## Modules

- `leaderboard` — a **span-counting skiplist + hashmap** (the Redis sorted-set model) giving O(log N)
  **updates**, **top-K**, and **rank-of-user**, with **rank-around-me**, a **tie-break encoded into
  the score**, max-wins/delta submissions, and idempotent ingest. `main()` prints the trace and a
  100k-member scale check.

## Build

```
mvn -q -o compile
```

Then run the demo:

```
java -cp leaderboard/target/classes com.codivora.education.hldp.leaderboard.LeaderboardDemo
```

package com.codivora.education.hldp.leaderboard;

import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

public final class LeaderboardDemo {
  private LeaderboardDemo() {}

  public static void main(String[] args) {
    Leaderboard lb = new Leaderboard();
    updatesAndTopK(lb);
    rankAndAroundMe(lb);
    tieBreak(lb);
    maxWinsVersusDelta(lb);
    idempotentUpdates(lb);
    scale();
  }

  private static void updatesAndTopK(Leaderboard lb) {
    System.out.println("=== A. Updates (ZADD/ZINCRBY) + top-K (ZREVRANGE) ===");
    lb.recordAbsolute("Carol", 9200);
    lb.recordAbsolute("Alice", 9000);
    lb.recordAbsolute("Bob", 8500);
    lb.recordAbsolute("Erin", 8500);
    lb.recordAbsolute("Frank", 9200);
    lb.recordDelta("m-dave-1", "Dave", 7000);
    System.out.println("  top-5 -> " + render(lb.topK(5)));
    System.out.println(
        "  (order maintained on WRITE via skiplist insert; top-K is a log-N seek + K)\n");
  }

  private static void rankAndAroundMe(Leaderboard lb) {
    System.out.println("=== B. My rank (ZREVRANK, O(log N) span-walk) + rank-around-me ===");
    System.out.println(
        "  rank of Erin -> " + lb.rankOf("Erin").getAsInt() + " of " + lb.size() + " members");
    System.out.println("  around Erin (+-1) -> " + render(lb.aroundMe("Erin", 1)));
    System.out.println("  rank of unranked 'Nobody' -> " + lb.rankOf("Nobody"));
    System.out.println(
        "  skiplist levels used = " + lb.levels() + " (rank is summed span-widths, not a scan)\n");
  }

  private static void tieBreak(Leaderboard lb) {
    System.out.println("=== C. Ties broken deterministically: earlier submission ranks higher ===");
    System.out.println("  Carol and Frank both scored 9200; Carol submitted first");
    System.out.println(
        "  rank Carol="
            + lb.rankOf("Carol").getAsInt()
            + "  rank Frank="
            + lb.rankOf("Frank").getAsInt()
            + "  (tie encoded into the score: points then inverted-timestamp)\n");
  }

  private static void maxWinsVersusDelta(Leaderboard lb) {
    System.out.println("=== D. Absolute = max-wins; delta = additive ===");
    boolean lower = lb.recordAbsolute("Dave", 6000);
    System.out.println(
        "  recordAbsolute(Dave, 6000) applied=" + lower + " -> Dave stays " + lb.pointsOf("Dave"));
    lb.recordAbsolute("Dave", 9500);
    lb.recordDelta("m-bob-2", "Bob", 1000);
    System.out.println("  recordAbsolute(Dave, 9500) + recordDelta(Bob, +1000)");
    System.out.println("  top-3 -> " + render(lb.topK(3)) + "\n");
  }

  private static void idempotentUpdates(Leaderboard lb) {
    System.out.println("=== E. Idempotent ingest: a retried match result cannot double-count ===");
    lb.recordDelta("m-alice-9", "Alice", 500);
    int afterFirst = lb.pointsOf("Alice");
    boolean retry = lb.recordDelta("m-alice-9", "Alice", 500);
    System.out.println(
        "  Alice after first apply="
            + afterFirst
            + "; retry(sameMatchId) applied="
            + retry
            + " -> Alice still "
            + lb.pointsOf("Alice")
            + "\n");
  }

  private static void scale() {
    System.out.println("=== F. Scale: rank stays O(log N) at 100k members ===");
    Leaderboard big = new Leaderboard();
    Random random = new Random(1);
    IntStream.range(0, 100_000)
        .forEach(i -> big.recordAbsolute("p" + i, random.nextInt(1_000_000)));
    System.out.println(
        "  members=" + big.size() + " skiplist levels=" + big.levels() + " (~log2(100k)=17)");
    System.out.println("  top-3 -> " + render(big.topK(3)));
    System.out.println(
        "  rank of p12345 -> "
            + big.rankOf("p12345").getAsInt()
            + " (found by a ~17-hop span-walk, nothing scanned)");
  }

  private static String render(List<LeaderboardEntry> entries) {
    return entries.stream()
        .map(e -> "#" + e.rank() + " " + e.member() + "(" + e.points() + ")")
        .reduce((a, b) -> a + ", " + b)
        .orElse("<empty>");
  }
}

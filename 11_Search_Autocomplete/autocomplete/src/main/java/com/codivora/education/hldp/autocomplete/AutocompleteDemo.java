package com.codivora.education.hldp.autocomplete;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class AutocompleteDemo {
  private AutocompleteDemo() {}

  public static void main(String[] args) {
    bubbleUpTrie();
    timeDecayRanking();
    trendingMergeAndSnapshotSwap();
  }

  private static void bubbleUpTrie() {
    System.out.println(
        "=== A. Trie with top-K precomputed at each node (bubble-up build), K=3 ===");
    SuggestionTrie trie = new SuggestionTrie(3);
    Map.of("best", 900.0, "better", 500.0, "bet", 300.0, "bee", 80.0, "be", 40.0)
        .forEach(trie::insert);
    trie.build();
    System.out.println(
        "  suggest('be')  -> "
            + render(trie.suggest("be"))
            + "   (stored at the node, returned as-is: no subtree scan)");
    System.out.println("  suggest('bet') -> " + render(trie.suggest("bet")));
    System.out.println("  suggest('bes') -> " + render(trie.suggest("bes")));
    System.out.println(
        "  suggest('z')   -> "
            + render(trie.suggest("z"))
            + "   (missing child -> empty in O(prefix), no scan)\n");
  }

  private static void timeDecayRanking() {
    System.out.println(
        "=== B. Ranking = time-decayed frequency (recent beats stale), lambda=0.05 ===");
    double lambda = 0.05;
    double pandemic = DecayRanking.decayedScore(Map.of(365, 100_000), lambda);
    double election = DecayRanking.decayedScore(Map.of(1, 2000, 2, 1500, 3, 1000), lambda);
    System.out.printf("  'pandemic' 100000 hits a YEAR ago -> decayed score %.1f%n", pandemic);
    System.out.printf("  'election' 4500 hits THIS WEEK     -> decayed score %.1f%n", election);
    System.out.println(
        "  a climbing-now term outranks a once-huge-but-old one, no special logic\n");
  }

  private static void trendingMergeAndSnapshotSwap() {
    System.out.println(
        "=== C. Batch trie + tiny real-time trending trie, merged per query (K=5) ===");
    AutocompleteService service =
        new AutocompleteService(5, 20.0, batchV0(), trendingWith("earthquake", 400.0));

    System.out.println("  batch-only 'e'        -> " + render(batchV0().suggest("e")));
    System.out.println(
        "  merged   'e' (v"
            + service.version()
            + ")     -> "
            + render(service.suggest("e"))
            + "   <- 'earthquake' spikes in minutes and surfaces above day-old batch");

    System.out.println(
        "\n=== D. Atomic snapshot swap: rebuild offline, flip the pointer, zero downtime ===");
    service.swapBatchSnapshot(batchV1ElectricBreaking());
    System.out.println(
        "  after nightly rebuild -> swapped to v"
            + service.version()
            + " (old snapshot served every read until the pointer flip)");
    System.out.println(
        "  merged   'e' (v"
            + service.version()
            + ")     -> "
            + render(service.suggest("e"))
            + "   <- 'electric' now tops batch; trending still merged in");
  }

  private static SuggestionTrie batchV0() {
    SuggestionTrie trie = new SuggestionTrie(5);
    Map.of("election", 5000.0, "electric", 1200.0, "email", 800.0, "elephant", 300.0)
        .forEach(trie::insert);
    trie.build();
    return trie;
  }

  private static SuggestionTrie batchV1ElectricBreaking() {
    SuggestionTrie trie = new SuggestionTrie(5);
    Map.of("election", 5000.0, "electric", 9000.0, "email", 800.0, "elephant", 300.0)
        .forEach(trie::insert);
    trie.build();
    return trie;
  }

  private static SuggestionTrie trendingWith(String term, double score) {
    SuggestionTrie trie = new SuggestionTrie(5);
    trie.insert(term, score);
    trie.build();
    return trie;
  }

  private static String render(List<Suggestion> suggestions) {
    return suggestions.stream()
        .map(s -> s.term() + "(" + (long) s.score() + ")")
        .collect(Collectors.joining(", ", "[", "]"));
  }
}

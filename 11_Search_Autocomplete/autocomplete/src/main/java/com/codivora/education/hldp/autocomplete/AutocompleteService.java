package com.codivora.education.hldp.autocomplete;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

final class AutocompleteService {
  private final int k;
  private final double trendingBoost;
  private volatile SuggestionTrie batch;
  private volatile SuggestionTrie trending;
  private volatile int version = 0;

  AutocompleteService(int k, double trendingBoost, SuggestionTrie batch, SuggestionTrie trending) {
    this.k = k;
    this.trendingBoost = trendingBoost;
    this.batch = batch;
    this.trending = trending;
  }

  void swapBatchSnapshot(SuggestionTrie freshBatch) {
    this.batch = freshBatch;
    this.version++;
  }

  void swapTrending(SuggestionTrie freshTrending) {
    this.trending = freshTrending;
  }

  int version() {
    return version;
  }

  List<Suggestion> suggest(String prefix) {
    Stream<Suggestion> batchHits = batch.suggest(prefix).stream();
    Stream<Suggestion> trendingHits =
        trending.suggest(prefix).stream()
            .map(s -> new Suggestion(s.term(), s.score() * trendingBoost));
    return Stream.concat(batchHits, trendingHits)
        .collect(
            Collectors.toMap(Suggestion::term, s -> s, (a, b) -> a.score() >= b.score() ? a : b))
        .values()
        .stream()
        .sorted(
            Comparator.comparingDouble(Suggestion::score)
                .reversed()
                .thenComparing(Suggestion::term))
        .limit(k)
        .toList();
  }
}

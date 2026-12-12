package com.codivora.education.hldp.autocomplete;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

final class SuggestionTrie {
  private final int k;
  private final TrieNode root = new TrieNode();

  SuggestionTrie(int k) {
    this.k = k;
  }

  void insert(String term, double score) {
    TrieNode node = root;
    for (char c : term.toCharArray()) {
      node = node.children.computeIfAbsent(c, ignored -> new TrieNode());
    }
    node.word = true;
    node.term = term;
    node.score = score;
  }

  void build() {
    bubbleUp(root);
  }

  List<Suggestion> suggest(String prefix) {
    TrieNode node = root;
    for (char c : prefix.toCharArray()) {
      node = node.children.get(c);
      if (node == null) {
        return List.of();
      }
    }
    return node.topK;
  }

  private void bubbleUp(TrieNode node) {
    node.children.values().forEach(this::bubbleUp);
    Stream<Suggestion> own =
        node.word ? Stream.of(new Suggestion(node.term, node.score)) : Stream.empty();
    Stream<Suggestion> fromChildren =
        node.children.values().stream().flatMap(child -> child.topK.stream());
    node.topK =
        Stream.concat(own, fromChildren)
            .sorted(
                Comparator.comparingDouble(Suggestion::score)
                    .reversed()
                    .thenComparing(Suggestion::term))
            .limit(k)
            .toList();
  }
}

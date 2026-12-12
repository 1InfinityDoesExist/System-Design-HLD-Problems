package com.codivora.education.hldp.autocomplete;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

final class TrieNode {
  final Map<Character, TrieNode> children = new TreeMap<>();
  boolean word = false;
  String term = null;
  double score = 0;
  List<Suggestion> topK = List.of();
}

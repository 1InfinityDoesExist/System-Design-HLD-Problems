package com.codivora.education.hldp.autocomplete;

import java.util.Map;

final class DecayRanking {
  private DecayRanking() {}

  static double decayedScore(Map<Integer, Integer> countsByAgeDays, double lambda) {
    return countsByAgeDays.entrySet().stream()
        .mapToDouble(e -> e.getValue() * Math.exp(-lambda * e.getKey()))
        .sum();
  }
}

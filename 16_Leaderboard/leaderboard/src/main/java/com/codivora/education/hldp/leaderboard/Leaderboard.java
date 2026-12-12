package com.codivora.education.hldp.leaderboard;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.IntStream;

final class Leaderboard {
  private static final long BASE = 10_000_000_000L;

  private final SkipList board = new SkipList();
  private final Map<String, Integer> points = new HashMap<>();
  private final Set<String> processedMatches = new HashSet<>();
  private long timestamp = 0;

  boolean recordDelta(String matchId, String member, int delta) {
    if (!processedMatches.add(matchId)) {
      return false;
    }
    apply(member, points.getOrDefault(member, 0) + delta);
    return true;
  }

  boolean recordAbsolute(String member, int score) {
    if (score <= points.getOrDefault(member, Integer.MIN_VALUE)) {
      return false;
    }
    apply(member, score);
    return true;
  }

  int pointsOf(String member) {
    return points.getOrDefault(member, 0);
  }

  OptionalInt rankOf(String member) {
    return board.rankOf(member);
  }

  long size() {
    return board.size();
  }

  int levels() {
    return board.levels();
  }

  List<LeaderboardEntry> topK(int k) {
    List<String> members = board.topK(k);
    return IntStream.range(0, members.size())
        .mapToObj(i -> new LeaderboardEntry(i, members.get(i), pointsOf(members.get(i))))
        .toList();
  }

  List<LeaderboardEntry> aroundMe(String member, int radius) {
    OptionalInt rank = board.rankOf(member);
    if (rank.isEmpty()) {
      return List.of();
    }
    int start = Math.max(0, rank.getAsInt() - radius);
    List<String> window = board.range(start, rank.getAsInt() + radius);
    return IntStream.range(0, window.size())
        .mapToObj(i -> new LeaderboardEntry(start + i, window.get(i), pointsOf(window.get(i))))
        .toList();
  }

  private void apply(String member, int newPoints) {
    long key = (long) newPoints * BASE + (BASE - ++timestamp);
    board.upsert(member, key);
    points.put(member, newPoints);
  }
}

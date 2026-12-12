package com.codivora.education.hldp.feed;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

final class SocialGraph {
  private final Map<String, Set<String>> followers = new ConcurrentHashMap<>();
  private final Map<String, Set<String>> followees = new ConcurrentHashMap<>();
  private final int celebrityThreshold;

  SocialGraph(int celebrityThreshold) {
    this.celebrityThreshold = celebrityThreshold;
  }

  void follow(String follower, String author) {
    followers.computeIfAbsent(author, key -> new LinkedHashSet<>()).add(follower);
    followees.computeIfAbsent(follower, key -> new LinkedHashSet<>()).add(author);
  }

  List<String> followersOf(String author) {
    return List.copyOf(followers.getOrDefault(author, Set.of()));
  }

  List<String> followeesOf(String user) {
    return List.copyOf(followees.getOrDefault(user, Set.of()));
  }

  int followerCount(String author) {
    return followers.getOrDefault(author, Set.of()).size();
  }

  boolean isCelebrity(String author) {
    return followerCount(author) >= celebrityThreshold;
  }
}

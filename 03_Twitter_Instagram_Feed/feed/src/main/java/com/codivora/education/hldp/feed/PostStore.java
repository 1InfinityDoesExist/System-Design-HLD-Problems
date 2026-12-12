package com.codivora.education.hldp.feed;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

final class PostStore {
  private final Map<String, Post> byId = new ConcurrentHashMap<>();
  private final Map<String, List<String>> authorIndex = new ConcurrentHashMap<>();

  void save(Post post) {
    byId.put(post.id(), post);
    authorIndex.computeIfAbsent(post.author(), key -> new ArrayList<>()).add(post.id());
  }

  void delete(String postId) {
    byId.computeIfPresent(postId, (key, post) -> post.tombstone());
  }

  List<Post> recentByAuthor(String author, int limit) {
    List<String> ids = new ArrayList<>(authorIndex.getOrDefault(author, List.of()));
    Collections.reverse(ids);
    return ids.stream()
        .map(byId::get)
        .filter(Objects::nonNull)
        .filter(post -> !post.deleted())
        .limit(limit)
        .toList();
  }

  List<Post> hydrate(List<String> postIds) {
    return postIds.stream()
        .map(byId::get)
        .filter(Objects::nonNull)
        .filter(post -> !post.deleted())
        .toList();
  }
}

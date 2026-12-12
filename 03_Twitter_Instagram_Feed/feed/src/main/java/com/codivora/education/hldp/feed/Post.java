package com.codivora.education.hldp.feed;

record Post(String id, String author, long score, String text, boolean deleted) {
  Post {
    if (id == null || id.isBlank()) {
      throw new IllegalArgumentException("post id required");
    }
    if (author == null || author.isBlank()) {
      throw new IllegalArgumentException("author required");
    }
  }

  Post tombstone() {
    return new Post(id, author, score, text, true);
  }
}

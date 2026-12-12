package com.codivora.education.hldp.streaming;

import java.util.HashSet;
import java.util.Set;

final class CdnEdge {
  private final String city;
  private final int latencyMs;
  private final Set<String> cache = new HashSet<>();

  CdnEdge(String city, int latencyMs) {
    this.city = city;
    this.latencyMs = latencyMs;
  }

  String city() {
    return city;
  }

  int latencyMs() {
    return latencyMs;
  }

  boolean has(String key) {
    return cache.contains(key);
  }

  void store(String key) {
    cache.add(key);
  }
}

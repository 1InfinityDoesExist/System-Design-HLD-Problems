package com.codivora.education.hldp.streaming;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class Cdn {
  record FetchResult(String servedBy, int latencyMs, boolean originFetched) {}

  private final List<CdnEdge> edges;
  private final Set<String> shield = new HashSet<>();
  private final int shieldLatencyMs;
  private final int originLatencyMs;
  private int originFetches;

  Cdn(List<CdnEdge> edges, int shieldLatencyMs, int originLatencyMs) {
    this.edges = edges;
    this.shieldLatencyMs = shieldLatencyMs;
    this.originLatencyMs = originLatencyMs;
  }

  CdnEdge nearest(String viewerCity) {
    return edges.stream()
        .filter(edge -> edge.city().equals(viewerCity))
        .findFirst()
        .orElseGet(
            () -> edges.stream().min(Comparator.comparingInt(CdnEdge::latencyMs)).orElseThrow());
  }

  FetchResult fetch(CdnEdge edge, String key) {
    if (edge.has(key)) {
      return new FetchResult(edge.city() + " edge HIT", edge.latencyMs(), false);
    }
    if (shield.contains(key)) {
      edge.store(key);
      return new FetchResult("shield HIT (edge filled)", edge.latencyMs() + shieldLatencyMs, false);
    }
    originFetches++;
    shield.add(key);
    edge.store(key);
    return new FetchResult(
        "ORIGIN fetch (shield+edge filled)",
        edge.latencyMs() + shieldLatencyMs + originLatencyMs,
        true);
  }

  int coalesce(CdnEdge edge, String key, int concurrentRequests) {
    int before = originFetches;
    fetch(edge, key);
    return concurrentRequests - (originFetches - before);
  }

  void prewarm(CdnEdge edge, List<String> keys) {
    keys.forEach(
        key -> {
          shield.add(key);
          edge.store(key);
        });
  }

  int originFetches() {
    return originFetches;
  }
}

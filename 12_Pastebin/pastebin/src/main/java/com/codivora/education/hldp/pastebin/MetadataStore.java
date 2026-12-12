package com.codivora.education.hldp.pastebin;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

final class MetadataStore {
  private final Map<String, PasteMetadata> rows = new ConcurrentHashMap<>();

  void put(PasteMetadata metadata) {
    rows.put(metadata.key(), metadata);
  }

  Optional<PasteMetadata> get(String key) {
    return Optional.ofNullable(rows.get(key));
  }

  void delete(String key) {
    rows.remove(key);
  }

  synchronized boolean burnIfUnburned(String key) {
    PasteMetadata metadata = rows.get(key);
    if (metadata == null || metadata.burned()) {
      return false;
    }
    metadata.markBurned();
    return true;
  }

  List<PasteMetadata> expiredAsOf(long now) {
    return rows.values().stream()
        .filter(row -> row.expiresAt().map(at -> at <= now).orElse(false))
        .toList();
  }

  int rowCount() {
    return rows.size();
  }
}

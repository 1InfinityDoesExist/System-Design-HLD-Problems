package com.codivora.education.hldp.distcache;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

final class BackingStore {
  private final Map<String, String> rows = new HashMap<>();
  private int reads = 0;
  private int writes = 0;

  Optional<String> read(String key) {
    reads++;
    return Optional.ofNullable(rows.get(key));
  }

  void write(String key, String value) {
    writes++;
    rows.put(key, value);
  }

  int reads() {
    return reads;
  }

  int writes() {
    return writes;
  }
}

package com.codivora.education.hldp.kvstore;

import java.util.List;
import java.util.Map;

record ReadResult(VersionedValue winner, Map<String, Long> versionsRead, List<String> repaired) {
  String display() {
    return winner == null ? "<none>" : winner.value() + " (v" + winner.version() + ")";
  }
}

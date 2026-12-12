package com.codivora.education.hldp.kvstore;

import java.util.List;

record PutResult(
    long version,
    List<String> preferenceList,
    List<String> written,
    List<String> hinted,
    boolean acked) {
  int acks() {
    return written.size() + hinted.size();
  }
}

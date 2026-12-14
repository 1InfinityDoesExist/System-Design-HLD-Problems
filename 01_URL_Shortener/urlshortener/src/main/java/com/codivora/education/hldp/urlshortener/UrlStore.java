package com.codivora.education.hldp.urlshortener;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

final class UrlStore {
  private final Map<String, UrlRecord> byCode = new ConcurrentHashMap<>();

  boolean save(UrlRecord record) {
    return byCode.putIfAbsent(record.code(), record) == null;
  }

  Optional<String> ownerOf(String code) {
    return Optional.ofNullable(byCode.get(code)).map(UrlRecord::longUrl);
  }

  ExpandResult expand(String code, Instant now) {
    UrlRecord record = byCode.get(code);
    if (record == null) {
      return new ExpandResult.NotFound(code);
    }
    if (record.isExpired(now)) {
      return new ExpandResult.Gone(code);
    }
    return new ExpandResult.Found(code, record.longUrl());
  }

  int size() {
    return byCode.size();
  }
}

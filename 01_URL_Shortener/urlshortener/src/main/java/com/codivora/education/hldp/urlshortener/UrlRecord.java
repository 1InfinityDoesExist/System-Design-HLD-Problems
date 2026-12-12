package com.codivora.education.hldp.urlshortener;

import java.time.Instant;

record UrlRecord(String code, String longUrl, Instant createdAt, Instant expiresAt) {
  UrlRecord {
    if (code == null || code.isBlank()) {
      throw new IllegalArgumentException("code required");
    }
    if (longUrl == null || longUrl.isBlank()) {
      throw new IllegalArgumentException("longUrl required");
    }
  }

  boolean isExpired(Instant now) {
    return expiresAt != null && !now.isBefore(expiresAt);
  }
}

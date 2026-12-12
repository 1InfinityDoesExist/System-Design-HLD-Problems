package com.codivora.education.hldp.urlshortener;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;

final class HashStrategy implements ShortenStrategy {
  private final UrlStore store;
  private final int codeLength;
  private int lastRetryCount;

  HashStrategy(UrlStore store, int codeLength) {
    this.store = store;
    this.codeLength = codeLength;
  }

  @Override
  public UrlRecord shorten(String longUrl, Instant now, Duration ttl) {
    lastRetryCount = 0;
    return resolve(longUrl, now, ttl, 0);
  }

  int lastRetryCount() {
    return lastRetryCount;
  }

  private UrlRecord resolve(String longUrl, Instant now, Duration ttl, int salt) {
    String candidate = codeFor(longUrl, salt);
    String owner = store.ownerOf(candidate).orElse(null);
    if (owner == null) {
      UrlRecord record = new UrlRecord(candidate, longUrl, now, expiryOf(now, ttl));
      store.save(record);
      return record;
    }
    if (owner.equals(longUrl)) {
      return new UrlRecord(candidate, longUrl, now, expiryOf(now, ttl));
    }
    lastRetryCount++;
    return resolve(longUrl, now, ttl, salt + 1);
  }

  private String codeFor(String longUrl, int salt) {
    String seed = salt == 0 ? longUrl : longUrl + "#" + salt;
    String padded = ("0".repeat(codeLength) + Base62.encode(digest(seed)));
    return padded.substring(padded.length() - codeLength);
  }

  private static long digest(String seed) {
    try {
      byte[] bytes =
          MessageDigest.getInstance("SHA-256").digest(seed.getBytes(StandardCharsets.UTF_8));
      long value = 0;
      for (int i = 0; i < 8; i++) {
        value = (value << 8) | (bytes[i] & 0xFF);
      }
      return value & Long.MAX_VALUE;
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  private static Instant expiryOf(Instant now, Duration ttl) {
    return ttl == null ? null : now.plus(ttl);
  }

  @Override
  public String name() {
    return "hash(SHA-256)+truncate";
  }
}

package com.codivora.education.hldp.urlshortener;

import java.time.Duration;
import java.time.Instant;

final class CounterStrategy implements ShortenStrategy {
  private final AppServer idSource;
  private final UrlStore store;
  private final boolean randomize;

  CounterStrategy(AppServer idSource, UrlStore store, boolean randomize) {
    this.idSource = idSource;
    this.store = store;
    this.randomize = randomize;
  }

  @Override
  public UrlRecord shorten(String longUrl, Instant now, Duration ttl) {
    long id = idSource.nextId();
    long encoded = randomize ? Scrambler.scramble(id) : id;
    String code = Base62.encode(encoded);
    UrlRecord record = new UrlRecord(code, longUrl, now, expiryOf(now, ttl));
    store.save(record);
    return record;
  }

  @Override
  public String name() {
    return "counter+base62" + (randomize ? " (randomized)" : " (raw sequential)");
  }

  private static Instant expiryOf(Instant now, Duration ttl) {
    return ttl == null ? null : now.plus(ttl);
  }
}

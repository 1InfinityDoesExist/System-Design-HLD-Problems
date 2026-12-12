package com.codivora.education.hldp.urlshortener;

import java.time.Duration;
import java.time.Instant;

interface ShortenStrategy {
  UrlRecord shorten(String longUrl, Instant now, Duration ttl);

  String name();
}

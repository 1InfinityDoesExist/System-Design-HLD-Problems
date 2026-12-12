package com.codivora.education.hldp.ratelimiter;

interface RateLimiter {
  boolean allow(String clientId);

  String name();
}

package com.codivora.education.hldp.notification;

enum Priority {
  P0_TRANSACTIONAL,
  P1_PRODUCT,
  P2_MARKETING;

  boolean bypassesRateLimit() {
    return this == P0_TRANSACTIONAL;
  }
}

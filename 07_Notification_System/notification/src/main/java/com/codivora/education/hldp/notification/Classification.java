package com.codivora.education.hldp.notification;

enum Classification {
  DELIVERED,
  PERMANENT,
  RETRYABLE;

  static Classification of(int code) {
    if (code >= 200 && code < 300) {
      return DELIVERED;
    }
    if (code >= 400 && code < 500) {
      return PERMANENT;
    }
    return RETRYABLE;
  }
}

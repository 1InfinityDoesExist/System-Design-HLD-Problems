package com.codivora.education.hldp.pastebin;

enum ReadStatus {
  OK(200),
  UNAUTHORIZED(403),
  NOT_FOUND(404),
  GONE(410);

  private final int httpCode;

  ReadStatus(int httpCode) {
    this.httpCode = httpCode;
  }

  int httpCode() {
    return httpCode;
  }
}

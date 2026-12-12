package com.codivora.education.hldp.pastebin;

record ReadResult(ReadStatus status, String content) {
  static ReadResult ok(String content) {
    return new ReadResult(ReadStatus.OK, content);
  }

  static ReadResult error(ReadStatus status) {
    return new ReadResult(status, null);
  }
}

package com.codivora.education.hldp.pastebin;

import java.util.Optional;

record CreatePasteRequest(
    String content,
    Optional<Long> ttlSeconds,
    Visibility visibility,
    Optional<String> password,
    boolean burnAfterRead) {

  static CreatePasteRequest unlisted(String content, Optional<Long> ttlSeconds) {
    return new CreatePasteRequest(
        content, ttlSeconds, Visibility.UNLISTED, Optional.empty(), false);
  }

  static CreatePasteRequest burnAfterRead(String content) {
    return new CreatePasteRequest(
        content, Optional.empty(), Visibility.UNLISTED, Optional.empty(), true);
  }

  static CreatePasteRequest passwordProtected(String content, String password) {
    return new CreatePasteRequest(
        content, Optional.empty(), Visibility.PASSWORD, Optional.of(password), false);
  }
}

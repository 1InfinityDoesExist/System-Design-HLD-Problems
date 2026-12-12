package com.codivora.education.hldp.pastebin;

import java.util.Optional;

final class PasteMetadata {
  private final String key;
  private final String contentRef;
  private final String inlineContent;
  private final int size;
  private final Long expiresAt;
  private final Visibility visibility;
  private final String passwordHash;
  private final boolean burnAfterRead;
  private boolean burned = false;

  PasteMetadata(
      String key,
      String contentRef,
      String inlineContent,
      int size,
      Long expiresAt,
      Visibility visibility,
      String passwordHash,
      boolean burnAfterRead) {
    this.key = key;
    this.contentRef = contentRef;
    this.inlineContent = inlineContent;
    this.size = size;
    this.expiresAt = expiresAt;
    this.visibility = visibility;
    this.passwordHash = passwordHash;
    this.burnAfterRead = burnAfterRead;
  }

  String key() {
    return key;
  }

  Optional<String> contentRef() {
    return Optional.ofNullable(contentRef);
  }

  Optional<String> inlineContent() {
    return Optional.ofNullable(inlineContent);
  }

  int size() {
    return size;
  }

  Optional<Long> expiresAt() {
    return Optional.ofNullable(expiresAt);
  }

  Visibility visibility() {
    return visibility;
  }

  Optional<String> passwordHash() {
    return Optional.ofNullable(passwordHash);
  }

  boolean burnAfterRead() {
    return burnAfterRead;
  }

  boolean burned() {
    return burned;
  }

  void markBurned() {
    this.burned = true;
  }
}

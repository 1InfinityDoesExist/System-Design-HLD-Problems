package com.codivora.education.hldp.pastebin;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;

final class PasteService {
  private final KeyGenerationService keys;
  private final MetadataStore metadata;
  private final BlobStore blobs;
  private final LogicalClock clock;
  private final int inlineThreshold;
  private final int maxSize;

  PasteService(
      KeyGenerationService keys,
      MetadataStore metadata,
      BlobStore blobs,
      LogicalClock clock,
      int inlineThreshold,
      int maxSize) {
    this.keys = keys;
    this.metadata = metadata;
    this.blobs = blobs;
    this.clock = clock;
    this.inlineThreshold = inlineThreshold;
    this.maxSize = maxSize;
  }

  String createPaste(CreatePasteRequest request) {
    if (request.content().isBlank()) {
      throw new IllegalArgumentException("paste content must not be blank");
    }
    int size = request.content().length();
    if (size > maxSize) {
      throw new IllegalArgumentException("paste exceeds max size " + maxSize);
    }
    String key = keys.next();
    Long expiresAt = request.ttlSeconds().map(ttl -> clock.now() + ttl).orElse(null);
    String passwordHash = request.password().map(PasteService::hash).orElse(null);
    boolean inline = size <= inlineThreshold;
    String contentRef = inline ? null : blobs.put(key, request.content());
    String inlineContent = inline ? request.content() : null;
    metadata.put(
        new PasteMetadata(
            key,
            contentRef,
            inlineContent,
            size,
            expiresAt,
            request.visibility(),
            passwordHash,
            request.burnAfterRead()));
    return key;
  }

  ReadResult readPaste(String key, Optional<String> password) {
    Optional<PasteMetadata> found = metadata.get(key);
    if (found.isEmpty()) {
      return ReadResult.error(ReadStatus.NOT_FOUND);
    }
    PasteMetadata paste = found.get();
    if (paste.expiresAt().map(at -> at <= clock.now()).orElse(false)) {
      return ReadResult.error(ReadStatus.GONE);
    }
    if (paste.visibility() == Visibility.PASSWORD && !passwordMatches(paste, password)) {
      return ReadResult.error(ReadStatus.UNAUTHORIZED);
    }
    if (paste.burnAfterRead() && !metadata.burnIfUnburned(key)) {
      return ReadResult.error(ReadStatus.GONE);
    }
    String content = fetchContent(paste);
    if (paste.burnAfterRead()) {
      paste.contentRef().ifPresent(blobs::delete);
    }
    return ReadResult.ok(content);
  }

  int sweepExpired() {
    var expired = metadata.expiredAsOf(clock.now());
    expired.forEach(this::purge);
    return expired.size();
  }

  boolean isInlined(String key) {
    return metadata.get(key).map(paste -> paste.inlineContent().isPresent()).orElse(false);
  }

  private String fetchContent(PasteMetadata paste) {
    return paste
        .inlineContent()
        .orElseGet(() -> blobs.get(paste.contentRef().orElseThrow()).orElseThrow());
  }

  private void purge(PasteMetadata paste) {
    paste.contentRef().ifPresent(blobs::delete);
    metadata.delete(paste.key());
  }

  private boolean passwordMatches(PasteMetadata paste, Optional<String> supplied) {
    return supplied.map(PasteService::hash).equals(paste.passwordHash());
  }

  private static String hash(String value) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}

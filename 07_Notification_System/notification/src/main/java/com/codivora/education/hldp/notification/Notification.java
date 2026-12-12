package com.codivora.education.hldp.notification;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

record Notification(
    String id,
    String eventId,
    String userId,
    Channel channel,
    String type,
    Priority priority,
    String body) {

  String idempotencyKey() {
    return sha256(eventId + "|" + userId + "|" + channel + "|" + type);
  }

  String shortKey() {
    return idempotencyKey().substring(0, 10);
  }

  private static String sha256(String value) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}

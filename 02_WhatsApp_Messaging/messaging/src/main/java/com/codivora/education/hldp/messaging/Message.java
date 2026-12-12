package com.codivora.education.hldp.messaging;

record Message(String id, String conversationId, String sender, long seq, String text) {
  Message {
    if (id == null || id.isBlank()) {
      throw new IllegalArgumentException("message id required");
    }
    if (conversationId == null || conversationId.isBlank()) {
      throw new IllegalArgumentException("conversationId required");
    }
  }
}

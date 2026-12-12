package com.codivora.education.hldp.messaging;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

final class MessageStore {
  private final Map<String, Long> nextSeq = new LinkedHashMap<>();
  private final Map<String, Message> acceptedById = new LinkedHashMap<>();
  private final Map<String, LinkedHashMap<String, Message>> inbox = new LinkedHashMap<>();

  Optional<Message> accept(
      String id, String conversationId, String sender, List<String> recipients, String text) {
    if (acceptedById.containsKey(id)) {
      return Optional.empty();
    }
    long seq = nextSeq.merge(conversationId, 1L, Long::sum);
    Message message = new Message(id, conversationId, sender, seq, text);
    acceptedById.put(id, message);
    recipients.forEach(
        recipient ->
            inbox.computeIfAbsent(recipient, key -> new LinkedHashMap<>()).put(id, message));
    return Optional.of(message);
  }

  void markDelivered(String recipient, String messageId) {
    Optional.ofNullable(inbox.get(recipient)).ifPresent(queue -> queue.remove(messageId));
  }

  List<Message> drainUndelivered(String recipient) {
    LinkedHashMap<String, Message> queue = inbox.getOrDefault(recipient, new LinkedHashMap<>());
    List<Message> pending =
        queue.values().stream().sorted(Comparator.comparingLong(Message::seq)).toList();
    queue.clear();
    return pending;
  }

  int pendingCount(String recipient) {
    return inbox.getOrDefault(recipient, new LinkedHashMap<>()).size();
  }
}

package com.codivora.education.hldp.notification;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

final class SimulatedProvider implements ChannelProvider {
  private final Channel channel;
  private final String name;
  private final Set<String> deadRecipients = new HashSet<>();
  private final Set<String> alwaysFail = new HashSet<>();
  private final Map<String, Integer> transientFailures = new HashMap<>();
  private final Map<String, Integer> attempts = new HashMap<>();

  SimulatedProvider(Channel channel, String name) {
    this.channel = channel;
    this.name = name;
  }

  SimulatedProvider deadRecipient(String userId) {
    deadRecipients.add(userId);
    return this;
  }

  SimulatedProvider alwaysFail(String notificationId) {
    alwaysFail.add(notificationId);
    return this;
  }

  SimulatedProvider transientFailures(String notificationId, int count) {
    transientFailures.put(notificationId, count);
    return this;
  }

  @Override
  public Channel channel() {
    return channel;
  }

  @Override
  public String name() {
    return name;
  }

  @Override
  public ProviderResponse send(Notification notification) {
    int attempt = attempts.merge(notification.id(), 1, Integer::sum);
    if (deadRecipients.contains(notification.userId())) {
      return new ProviderResponse(400, "invalid token/address");
    }
    if (alwaysFail.contains(notification.id())) {
      return new ProviderResponse(503, name + " unavailable");
    }
    if (attempt <= transientFailures.getOrDefault(notification.id(), 0)) {
      return new ProviderResponse(503, "transient " + name + " error");
    }
    return new ProviderResponse(200, "accepted by " + name);
  }
}

package com.codivora.education.hldp.messaging;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

final class SessionRegistry {
  private final Map<String, String> userToGateway = new ConcurrentHashMap<>();

  void connect(String user, String gateway) {
    userToGateway.put(user, gateway);
  }

  void disconnect(String user) {
    userToGateway.remove(user);
  }

  Optional<String> gatewayOf(String user) {
    return Optional.ofNullable(userToGateway.get(user));
  }

  boolean isOnline(String user) {
    return userToGateway.containsKey(user);
  }
}

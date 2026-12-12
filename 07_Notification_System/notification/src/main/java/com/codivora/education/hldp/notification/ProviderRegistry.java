package com.codivora.education.hldp.notification;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class ProviderRegistry {
  private final Map<Channel, ChannelProvider> providers = new ConcurrentHashMap<>();

  void register(ChannelProvider provider) {
    providers.put(provider.channel(), provider);
  }

  ChannelProvider get(Channel channel) {
    ChannelProvider provider = providers.get(channel);
    if (provider == null) {
      throw new IllegalArgumentException("no provider registered for " + channel);
    }
    return provider;
  }

  List<String> describe() {
    return providers.values().stream()
        .map(provider -> provider.channel() + "->" + provider.name())
        .sorted()
        .toList();
  }
}

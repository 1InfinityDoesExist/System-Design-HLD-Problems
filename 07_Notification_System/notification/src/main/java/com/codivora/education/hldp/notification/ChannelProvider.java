package com.codivora.education.hldp.notification;

interface ChannelProvider {
  Channel channel();

  String name();

  ProviderResponse send(Notification notification);
}

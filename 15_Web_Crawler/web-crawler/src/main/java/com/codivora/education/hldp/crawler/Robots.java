package com.codivora.education.hldp.crawler;

import java.util.List;
import java.util.Map;

final class Robots {
  record Rules(List<String> disallow, long crawlDelay) {}

  private final Map<String, Rules> byHost;
  private final long defaultDelay;

  Robots(Map<String, Rules> byHost, long defaultDelay) {
    this.byHost = byHost;
    this.defaultDelay = defaultDelay;
  }

  boolean allowed(String host, String path) {
    Rules rules = byHost.get(host);
    return rules == null || rules.disallow().stream().noneMatch(path::startsWith);
  }

  long crawlDelay(String host) {
    Rules rules = byHost.get(host);
    return rules == null ? defaultDelay : rules.crawlDelay();
  }
}

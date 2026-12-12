package com.codivora.education.hldp.crawler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

final class WebCrawler {
  private final WebGraph web;
  private final Robots robots;
  private final BloomFilter urlSeen;
  private final UrlFrontier frontier = new UrlFrontier();
  private final Set<String> contentSeen = new HashSet<>();
  private final Map<String, Integer> hostCounts = new HashMap<>();
  private final List<String> trace = new ArrayList<>();
  private final int maxDepth;
  private final int perHostBudget;
  private int pagesStored = 0;
  private int urlDupSkips = 0;
  private int robotsDrops = 0;
  private int trapDrops = 0;
  private int contentDups = 0;

  WebCrawler(WebGraph web, Robots robots, BloomFilter urlSeen, int maxDepth, int perHostBudget) {
    this.web = web;
    this.robots = robots;
    this.urlSeen = urlSeen;
    this.maxDepth = maxDepth;
    this.perHostBudget = perHostBudget;
  }

  void seed(String url) {
    enqueue(url, url, 0);
  }

  CrawlReport crawl() {
    long now = 0;
    while (frontier.hasWork()) {
      now = Math.max(now, frontier.earliestReadyTime());
      UrlFrontier.Entry entry = frontier.poll(now);
      long delay = robots.crawlDelay(entry.host());
      Optional<Page> page = web.fetch(entry.url());
      if (page.isEmpty()) {
        trace.add(String.format("  t=%-2d FETCH %s -> 404", now, entry.url()));
        frontier.rearm(entry.host(), now + delay);
        continue;
      }
      if (!contentSeen.add(page.get().content())) {
        contentDups++;
        trace.add(
            String.format(
                "  t=%-2d FETCH %s -> CONTENT-DUP (alias, skip link-extract)", now, entry.url()));
        frontier.rearm(entry.host(), now + delay);
        continue;
      }
      pagesStored++;
      trace.add(
          String.format(
              "  t=%-2d FETCH %s [%s d=%d]", now, entry.url(), entry.host(), entry.depth()));
      page.get().links().forEach(link -> enqueue(entry.url(), link, entry.depth() + 1));
      frontier.rearm(entry.host(), now + delay);
    }
    return new CrawlReport(trace, pagesStored, urlDupSkips, robotsDrops, trapDrops, contentDups);
  }

  private void enqueue(String base, String rawLink, int depth) {
    String url = UrlNormalizer.canonicalize(base, rawLink);
    String host = UrlNormalizer.host(url);
    if (depth > maxDepth) {
      trapDrops++;
      trace.add("      - depth-cap " + url);
      return;
    }
    if (hostCounts.getOrDefault(host, 0) >= perHostBudget) {
      trapDrops++;
      trace.add("      - budget-cap " + url);
      return;
    }
    if (!robots.allowed(host, UrlNormalizer.path(url))) {
      robotsDrops++;
      trace.add("      - robots-drop " + url);
      return;
    }
    if (urlSeen.mightContain(url)) {
      urlDupSkips++;
      trace.add("      - bloom-skip " + url);
      return;
    }
    urlSeen.add(url);
    hostCounts.merge(host, 1, Integer::sum);
    frontier.add(new UrlFrontier.Entry(url, host, depth, depth == 0 ? 10 : 5));
    trace.add("      + queued " + url);
  }
}

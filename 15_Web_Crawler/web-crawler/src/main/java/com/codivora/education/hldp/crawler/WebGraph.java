package com.codivora.education.hldp.crawler;

import java.util.List;
import java.util.Map;
import java.util.Optional;

final class WebGraph {
  private final Map<String, Page> pages;

  WebGraph(Map<String, Page> pages) {
    this.pages = pages;
  }

  Optional<Page> fetch(String canonicalUrl) {
    if (canonicalUrl.startsWith("http://trap.local/cal?month=")) {
      return Optional.of(syntheticCalendar(canonicalUrl));
    }
    return Optional.ofNullable(pages.get(canonicalUrl));
  }

  private static Page syntheticCalendar(String canonicalUrl) {
    int month = Integer.parseInt(canonicalUrl.substring(canonicalUrl.indexOf("month=") + 6));
    return new Page(
        "calendar month " + month, List.of("http://trap.local/cal?month=" + (month + 1)));
  }
}

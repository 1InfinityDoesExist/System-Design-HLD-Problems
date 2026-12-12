package com.codivora.education.hldp.crawler;

import java.net.URI;
import java.util.Arrays;
import java.util.stream.Collectors;

final class UrlNormalizer {
  private UrlNormalizer() {}

  static String canonicalize(String base, String raw) {
    URI resolved = URI.create(base).resolve(raw.trim()).normalize();
    String scheme = resolved.getScheme().toLowerCase();
    String host = resolved.getHost().toLowerCase();
    int port = resolved.getPort();
    if ((scheme.equals("http") && port == 80) || (scheme.equals("https") && port == 443)) {
      port = -1;
    }
    String path = resolved.getPath().replaceAll("/{2,}", "/");
    if (path.isEmpty()) {
      path = "/";
    }
    String query = normalizeQuery(resolved.getQuery());
    return scheme
        + "://"
        + host
        + (port == -1 ? "" : ":" + port)
        + path
        + (query.isEmpty() ? "" : "?" + query);
  }

  static String host(String canonicalUrl) {
    return URI.create(canonicalUrl).getHost();
  }

  static String path(String canonicalUrl) {
    String p = URI.create(canonicalUrl).getPath();
    return p.isEmpty() ? "/" : p;
  }

  private static String normalizeQuery(String query) {
    if (query == null || query.isEmpty()) {
      return "";
    }
    return Arrays.stream(query.split("&"))
        .filter(param -> !isTracking(param))
        .sorted()
        .collect(Collectors.joining("&"));
  }

  private static boolean isTracking(String param) {
    String key = param.split("=", 2)[0].toLowerCase();
    return key.startsWith("utm_") || key.equals("sessionid") || key.equals("phpsessid");
  }
}

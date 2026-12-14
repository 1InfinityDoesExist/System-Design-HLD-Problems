package com.codivora.education.hldp.urlshortener;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

sealed interface ExpandResult {
  enum Kind {
    FOUND,
    NOT_FOUND,
    GONE
  }

  Map<Kind, Function<ExpandResult, String>> HTTP_LINES = httpLines();

  Kind kind();

  String code();

  record Found(String code, String longUrl) implements ExpandResult {
    @Override
    public Kind kind() {
      return Kind.FOUND;
    }
  }

  record NotFound(String code) implements ExpandResult {
    @Override
    public Kind kind() {
      return Kind.NOT_FOUND;
    }
  }

  record Gone(String code) implements ExpandResult {
    @Override
    public Kind kind() {
      return Kind.GONE;
    }
  }

  default String httpLine() {
    return HTTP_LINES.get(kind()).apply(this);
  }

  private static Map<Kind, Function<ExpandResult, String>> httpLines() {
    Map<Kind, Function<ExpandResult, String>> lines = new EnumMap<>(Kind.class);
    lines.put(Kind.FOUND, r -> "302 Found -> Location: " + ((Found) r).longUrl());
    lines.put(Kind.NOT_FOUND, r -> "404 Not Found (code '" + r.code() + "' never existed)");
    lines.put(Kind.GONE, r -> "410 Gone (code '" + r.code() + "' expired)");
    return lines;
  }
}

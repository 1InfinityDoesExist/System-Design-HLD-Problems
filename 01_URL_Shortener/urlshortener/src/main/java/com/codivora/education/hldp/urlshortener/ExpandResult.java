package com.codivora.education.hldp.urlshortener;

sealed interface ExpandResult {
  record Found(String longUrl) implements ExpandResult {}

  record NotFound(String code) implements ExpandResult {}

  record Gone(String code) implements ExpandResult {}

  default String httpLine() {
    return switch (this) {
      case Found found -> "302 Found -> Location: " + found.longUrl();
      case NotFound notFound -> "404 Not Found (code '" + notFound.code() + "' never existed)";
      case Gone gone -> "410 Gone (code '" + gone.code() + "' expired)";
    };
  }
}

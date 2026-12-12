package com.codivora.education.hldp.urlshortener;

record IdRange(long start, long end) {
  IdRange {
    if (end < start) {
      throw new IllegalArgumentException("empty range: " + start + ".." + end);
    }
  }

  boolean contains(long id) {
    return id >= start && id <= end;
  }
}

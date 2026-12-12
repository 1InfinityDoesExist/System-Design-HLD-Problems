package com.codivora.education.hldp.streaming;

record SegmentStat(
    int index,
    String rendition,
    double networkMbps,
    double downloadSeconds,
    double bufferAfter,
    double stallSeconds) {}

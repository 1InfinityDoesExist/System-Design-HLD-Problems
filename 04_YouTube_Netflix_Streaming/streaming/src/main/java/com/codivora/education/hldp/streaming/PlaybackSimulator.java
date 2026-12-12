package com.codivora.education.hldp.streaming;

import java.util.ArrayList;
import java.util.List;

final class PlaybackSimulator {
  private final Manifest manifest;
  private final AbrSelector abr;

  PlaybackSimulator(Manifest manifest, AbrSelector abr) {
    this.manifest = manifest;
    this.abr = abr;
  }

  List<SegmentStat> play(List<Double> networkTrace) {
    List<SegmentStat> stats = new ArrayList<>();
    Rendition current = abr.initial();
    double buffer = 0;
    for (int index = 0; index < networkTrace.size(); index++) {
      double network = networkTrace.get(index);
      double segmentMegabits = current.bitrateMbps() * manifest.segmentSeconds();
      double downloadSeconds = segmentMegabits / network;
      double stall = index == 0 ? 0 : Math.max(0, downloadSeconds - buffer);
      buffer = Math.max(0, buffer - downloadSeconds) + manifest.segmentSeconds();
      stats.add(new SegmentStat(index, current.name(), network, downloadSeconds, buffer, stall));
      abr.observe(network);
      current = abr.select(buffer, current);
    }
    return stats;
  }
}

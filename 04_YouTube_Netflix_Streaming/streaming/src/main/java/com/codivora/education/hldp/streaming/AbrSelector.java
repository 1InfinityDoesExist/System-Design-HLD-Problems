package com.codivora.education.hldp.streaming;

import java.util.List;

final class AbrSelector {
  private final List<Rendition> ladder;
  private final double safetyFactor;
  private final double upshiftBufferSeconds;
  private double estimateMbps;
  private boolean seeded;

  AbrSelector(List<Rendition> ladder, double safetyFactor, double upshiftBufferSeconds) {
    this.ladder = ladder;
    this.safetyFactor = safetyFactor;
    this.upshiftBufferSeconds = upshiftBufferSeconds;
  }

  Rendition initial() {
    return ladder.get(0);
  }

  void observe(double measuredMbps) {
    estimateMbps = seeded ? 0.6 * measuredMbps + 0.4 * estimateMbps : measuredMbps;
    seeded = true;
  }

  Rendition select(double bufferSeconds, Rendition current) {
    double budget = estimateMbps * safetyFactor;
    Rendition target =
        ladder.stream()
            .filter(rendition -> rendition.bitrateMbps() <= budget)
            .reduce((first, second) -> second)
            .orElse(ladder.get(0));
    boolean isUpshift = target.bitrateMbps() > current.bitrateMbps();
    if (isUpshift && bufferSeconds < upshiftBufferSeconds) {
      return current;
    }
    return target;
  }

  double estimateMbps() {
    return estimateMbps;
  }
}

package com.codivora.education.hldp.streaming;

record Rendition(String name, int height, double bitrateMbps) {
  Rendition {
    if (bitrateMbps <= 0) {
      throw new IllegalArgumentException("bitrate must be positive: " + bitrateMbps);
    }
  }
}

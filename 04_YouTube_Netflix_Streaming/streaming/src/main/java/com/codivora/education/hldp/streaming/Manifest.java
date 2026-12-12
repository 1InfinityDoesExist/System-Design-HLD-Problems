package com.codivora.education.hldp.streaming;

import java.util.Comparator;
import java.util.List;

record Manifest(String videoId, List<Rendition> ladder, int segmentCount, double segmentSeconds) {
  Manifest {
    ladder = ladder.stream().sorted(Comparator.comparingDouble(Rendition::bitrateMbps)).toList();
  }

  Rendition lowest() {
    return ladder.get(0);
  }

  String segmentKey(Rendition rendition, int index) {
    return videoId + "/" + rendition.name() + "/seg" + index;
  }
}

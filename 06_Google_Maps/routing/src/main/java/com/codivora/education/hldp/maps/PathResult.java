package com.codivora.education.hldp.maps;

import java.util.List;

record PathResult(List<String> path, double minutes, int nodesSettled) {
  boolean found() {
    return !path.isEmpty();
  }
}

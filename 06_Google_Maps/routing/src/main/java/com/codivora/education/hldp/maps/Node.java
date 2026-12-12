package com.codivora.education.hldp.maps;

record Node(String id, double x, double y) {
  double distanceKmTo(Node other) {
    double dx = x - other.x;
    double dy = y - other.y;
    return Math.sqrt(dx * dx + dy * dy);
  }
}

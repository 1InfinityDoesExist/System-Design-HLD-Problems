package com.codivora.education.hldp.maps;

final class Edge {
  private final String from;
  private final String to;
  private final double distanceKm;
  private double speedKmph;

  Edge(String from, String to, double distanceKm, double speedKmph) {
    this.from = from;
    this.to = to;
    this.distanceKm = distanceKm;
    this.speedKmph = speedKmph;
  }

  String from() {
    return from;
  }

  String to() {
    return to;
  }

  double travelMinutes() {
    return distanceKm / speedKmph * 60.0;
  }

  void setSpeedKmph(double speedKmph) {
    this.speedKmph = speedKmph;
  }
}

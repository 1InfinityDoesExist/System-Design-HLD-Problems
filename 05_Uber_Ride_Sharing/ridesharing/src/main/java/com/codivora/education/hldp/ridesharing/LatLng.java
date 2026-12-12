package com.codivora.education.hldp.ridesharing;

record LatLng(double lat, double lng) {
  private static final double EARTH_RADIUS_KM = 6371.0;

  double distanceKmTo(LatLng other) {
    double dLat = Math.toRadians(other.lat - lat);
    double dLng = Math.toRadians(other.lng - lng);
    double a =
        Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat))
                * Math.cos(Math.toRadians(other.lat))
                * Math.sin(dLng / 2)
                * Math.sin(dLng / 2);
    return EARTH_RADIUS_KM * 2 * Math.asin(Math.sqrt(a));
  }
}

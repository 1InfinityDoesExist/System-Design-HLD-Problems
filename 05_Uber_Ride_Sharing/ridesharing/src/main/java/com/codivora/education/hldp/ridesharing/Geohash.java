package com.codivora.education.hldp.ridesharing;

final class Geohash {
  private static final String BASE32 = "0123456789bcdefghjkmnpqrstuvwxyz";

  private Geohash() {}

  static String encode(double lat, double lng, int precision) {
    double[] latRange = {-90.0, 90.0};
    double[] lngRange = {-180.0, 180.0};
    StringBuilder hash = new StringBuilder();
    boolean even = true;
    int bit = 0;
    int value = 0;
    while (hash.length() < precision) {
      double[] range = even ? lngRange : latRange;
      double coordinate = even ? lng : lat;
      double mid = (range[0] + range[1]) / 2;
      if (coordinate > mid) {
        value = (value << 1) | 1;
        range[0] = mid;
      } else {
        value = value << 1;
        range[1] = mid;
      }
      even = !even;
      if (++bit == 5) {
        hash.append(BASE32.charAt(value));
        bit = 0;
        value = 0;
      }
    }
    return hash.toString();
  }
}

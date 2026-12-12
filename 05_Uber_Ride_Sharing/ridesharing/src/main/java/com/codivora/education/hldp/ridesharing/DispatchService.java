package com.codivora.education.hldp.ridesharing;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

final class DispatchService {
  private final GeoGrid grid;
  private final Map<String, DriverStatus> status = new ConcurrentHashMap<>();

  DispatchService(GeoGrid grid) {
    this.grid = grid;
  }

  void register(String driverId, LatLng position) {
    grid.update(driverId, position);
    status.put(driverId, DriverStatus.AVAILABLE);
  }

  void ping(String driverId, LatLng position) {
    grid.update(driverId, position);
  }

  boolean offer(String driverId) {
    return status.replace(driverId, DriverStatus.AVAILABLE, DriverStatus.OFFERED);
  }

  void release(String driverId) {
    status.replace(driverId, DriverStatus.OFFERED, DriverStatus.AVAILABLE);
  }

  boolean accept(String driverId) {
    return status.replace(driverId, DriverStatus.OFFERED, DriverStatus.ON_TRIP);
  }

  Optional<String> match(LatLng rider, double radiusKm) {
    List<Candidate> candidates =
        grid.nearby(rider, radiusKm).stream()
            .filter(candidate -> status.get(candidate.driverId()) == DriverStatus.AVAILABLE)
            .toList();
    return candidates.stream()
        .filter(candidate -> offer(candidate.driverId()))
        .findFirst()
        .map(
            candidate -> {
              accept(candidate.driverId());
              return candidate.driverId();
            });
  }

  Map<String, DriverStatus> statuses() {
    return status;
  }
}

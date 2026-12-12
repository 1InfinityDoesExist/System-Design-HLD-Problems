package com.codivora.education.hldp.ridesharing;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

final class GeoGrid {
  static final double CELL_SIZE_DEG = 0.01;

  private final Map<Cell, Set<String>> cellToDrivers = new ConcurrentHashMap<>();
  private final Map<String, Cell> driverCell = new ConcurrentHashMap<>();
  private final Map<String, LatLng> driverPosition = new ConcurrentHashMap<>();

  static Cell cellOf(LatLng point) {
    return new Cell(
        (int) Math.floor(point.lng() / CELL_SIZE_DEG),
        (int) Math.floor(point.lat() / CELL_SIZE_DEG));
  }

  static List<Cell> neighborhood(Cell center) {
    return IntStream.rangeClosed(-1, 1)
        .boxed()
        .flatMap(
            dy ->
                IntStream.rangeClosed(-1, 1)
                    .mapToObj(dx -> new Cell(center.x() + dx, center.y() + dy)))
        .toList();
  }

  boolean update(String driverId, LatLng point) {
    Cell target = cellOf(point);
    Cell previous = driverCell.get(driverId);
    driverPosition.put(driverId, point);
    if (target.equals(previous)) {
      return false;
    }
    if (previous != null) {
      cellToDrivers.getOrDefault(previous, Set.of()).remove(driverId);
    }
    cellToDrivers.computeIfAbsent(target, key -> new HashSet<>()).add(driverId);
    driverCell.put(driverId, target);
    return true;
  }

  List<Candidate> nearby(LatLng center, double radiusKm) {
    return neighborhood(cellOf(center)).stream()
        .flatMap(cell -> cellToDrivers.getOrDefault(cell, Set.of()).stream())
        .distinct()
        .map(
            id ->
                new Candidate(id, center.distanceKmTo(driverPosition.get(id)), driverCell.get(id)))
        .filter(candidate -> candidate.distanceKm() <= radiusKm)
        .sorted(Comparator.comparingDouble(Candidate::distanceKm))
        .toList();
  }

  int availableInCell(Cell cell, Map<String, DriverStatus> statuses) {
    return (int)
        cellToDrivers.getOrDefault(cell, Set.of()).stream()
            .filter(id -> statuses.get(id) == DriverStatus.AVAILABLE)
            .count();
  }
}

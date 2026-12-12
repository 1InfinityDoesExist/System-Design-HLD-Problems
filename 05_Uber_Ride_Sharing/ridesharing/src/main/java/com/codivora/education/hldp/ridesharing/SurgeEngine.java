package com.codivora.education.hldp.ridesharing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class SurgeEngine {
  private final Map<Cell, Integer> demand = new ConcurrentHashMap<>();

  void recordRequest(Cell cell) {
    demand.merge(cell, 1, Integer::sum);
  }

  double ratio(Cell cell, int supply) {
    return demand.getOrDefault(cell, 0) / (double) Math.max(supply, 1);
  }

  BigDecimal rawMultiplier(Cell cell, int supply) {
    double ratio = ratio(cell, supply);
    if (ratio <= 1.0) {
      return BigDecimal.ONE;
    }
    if (ratio <= 2.0) {
      return new BigDecimal("1.3");
    }
    if (ratio <= 3.0) {
      return new BigDecimal("1.8");
    }
    return new BigDecimal("2.5");
  }

  BigDecimal smoothedMultiplier(Cell cell, Map<Cell, Integer> supplyByCell) {
    double blended =
        GeoGrid.neighborhood(cell).stream()
            .filter(neighbor -> demand.containsKey(neighbor) || supplyByCell.containsKey(neighbor))
            .mapToDouble(
                neighbor ->
                    rawMultiplier(neighbor, supplyByCell.getOrDefault(neighbor, 0)).doubleValue())
            .average()
            .orElse(1.0);
    return BigDecimal.valueOf(blended).setScale(2, RoundingMode.HALF_UP);
  }
}

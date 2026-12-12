package com.codivora.education.hldp.ridesharing;

import java.math.BigDecimal;
import java.math.RoundingMode;

record FareQuote(
    BigDecimal base,
    BigDecimal distanceCharge,
    BigDecimal timeCharge,
    BigDecimal multiplier,
    BigDecimal total) {
  private static final BigDecimal BASE = new BigDecimal("2.50");
  private static final BigDecimal PER_KM = new BigDecimal("1.20");
  private static final BigDecimal PER_MINUTE = new BigDecimal("0.30");

  static FareQuote of(double distanceKm, double etaMinutes, BigDecimal multiplier) {
    BigDecimal distanceCharge =
        PER_KM.multiply(BigDecimal.valueOf(distanceKm)).setScale(2, RoundingMode.HALF_UP);
    BigDecimal timeCharge =
        PER_MINUTE.multiply(BigDecimal.valueOf(etaMinutes)).setScale(2, RoundingMode.HALF_UP);
    BigDecimal total =
        BASE.add(distanceCharge)
            .add(timeCharge)
            .multiply(multiplier)
            .setScale(2, RoundingMode.HALF_UP);
    return new FareQuote(BASE, distanceCharge, timeCharge, multiplier, total);
  }
}

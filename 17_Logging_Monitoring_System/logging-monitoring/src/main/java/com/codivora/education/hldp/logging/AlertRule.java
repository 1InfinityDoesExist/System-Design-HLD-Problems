package com.codivora.education.hldp.logging;

final class AlertRule {
  private final String name;
  private final double threshold;
  private final int forTicks;
  private AlertState state = AlertState.INACTIVE;
  private int breachStreak = 0;

  AlertRule(String name, double threshold, int forTicks) {
    this.name = name;
    this.threshold = threshold;
    this.forTicks = forTicks;
  }

  AlertState evaluate(double value) {
    if (value > threshold) {
      breachStreak++;
      state = breachStreak >= forTicks ? AlertState.FIRING : AlertState.PENDING;
    } else {
      breachStreak = 0;
      state = AlertState.INACTIVE;
    }
    return state;
  }

  String name() {
    return name;
  }

  double threshold() {
    return threshold;
  }

  int forTicks() {
    return forTicks;
  }
}

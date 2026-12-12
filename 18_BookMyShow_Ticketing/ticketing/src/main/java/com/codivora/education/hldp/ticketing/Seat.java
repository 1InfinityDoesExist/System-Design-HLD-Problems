package com.codivora.education.hldp.ticketing;

final class Seat {
  private final String id;
  private SeatStatus status = SeatStatus.AVAILABLE;
  private String heldBy;
  private long expiresAt;

  Seat(String id) {
    this.id = id;
  }

  String id() {
    return id;
  }

  SeatStatus status() {
    return status;
  }

  String heldBy() {
    return heldBy;
  }

  long expiresAt() {
    return expiresAt;
  }

  void hold(String user, long expiresAt) {
    this.status = SeatStatus.HELD;
    this.heldBy = user;
    this.expiresAt = expiresAt;
  }

  void book() {
    this.status = SeatStatus.BOOKED;
  }

  void makeAvailable() {
    this.status = SeatStatus.AVAILABLE;
    this.heldBy = null;
    this.expiresAt = 0;
  }
}

package com.codivora.education.hldp.ticketing;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class SeatInventory {
  private final Map<String, Seat> seats = new ConcurrentHashMap<>();

  SeatInventory(Collection<String> seatIds) {
    seatIds.forEach(id -> seats.put(id, new Seat(id)));
  }

  boolean claim(String seatId, String user, long now, long ttlSeconds) {
    Seat seat = require(seatId);
    synchronized (seat) {
      if (effectivelyAvailable(seat, now)) {
        seat.hold(user, now + ttlSeconds);
        return true;
      }
      return false;
    }
  }

  boolean claimAll(List<String> seatIds, String user, long now, long ttlSeconds) {
    List<String> ordered = seatIds.stream().sorted().toList();
    List<String> claimed = new ArrayList<>();
    for (String seatId : ordered) {
      if (claim(seatId, user, now, ttlSeconds)) {
        claimed.add(seatId);
      } else {
        claimed.forEach(id -> release(id, user));
        return false;
      }
    }
    return true;
  }

  boolean confirm(String seatId, String user, long now) {
    Seat seat = require(seatId);
    synchronized (seat) {
      if (seat.status() == SeatStatus.BOOKED && user.equals(seat.heldBy())) {
        return true;
      }
      if (seat.status() == SeatStatus.HELD
          && user.equals(seat.heldBy())
          && seat.expiresAt() > now) {
        seat.book();
        return true;
      }
      return false;
    }
  }

  boolean release(String seatId, String user) {
    Seat seat = require(seatId);
    synchronized (seat) {
      if (seat.status() == SeatStatus.HELD && user.equals(seat.heldBy())) {
        seat.makeAvailable();
        return true;
      }
      return false;
    }
  }

  int reapExpired(long now) {
    return (int) seats.values().stream().filter(seat -> expireIfDue(seat, now)).count();
  }

  SeatStatus statusOf(String seatId, long now) {
    Seat seat = require(seatId);
    synchronized (seat) {
      return effectivelyAvailable(seat, now) ? SeatStatus.AVAILABLE : seat.status();
    }
  }

  private boolean expireIfDue(Seat seat, long now) {
    synchronized (seat) {
      if (seat.status() == SeatStatus.HELD && seat.expiresAt() <= now) {
        seat.makeAvailable();
        return true;
      }
      return false;
    }
  }

  private boolean effectivelyAvailable(Seat seat, long now) {
    return seat.status() == SeatStatus.AVAILABLE
        || (seat.status() == SeatStatus.HELD && seat.expiresAt() <= now);
  }

  private Seat require(String seatId) {
    Seat seat = seats.get(seatId);
    if (seat == null) {
      throw new IllegalArgumentException("unknown seat " + seatId);
    }
    return seat;
  }
}

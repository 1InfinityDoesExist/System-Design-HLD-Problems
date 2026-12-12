package com.codivora.education.hldp.urlshortener;

final class AppServer {
  private final String name;
  private final TicketServer ticketServer;
  private IdRange range;
  private long cursor;

  AppServer(String name, TicketServer ticketServer) {
    this.name = name;
    this.ticketServer = ticketServer;
    this.range = ticketServer.leaseBlock();
    this.cursor = range.start();
  }

  long nextId() {
    if (cursor > range.end()) {
      range = ticketServer.leaseBlock();
      cursor = range.start();
    }
    return cursor++;
  }

  String name() {
    return name;
  }

  IdRange currentRange() {
    return range;
  }
}

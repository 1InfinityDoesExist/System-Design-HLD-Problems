package com.codivora.education.hldp.urlshortener;

import java.util.concurrent.atomic.AtomicLong;

final class TicketServer {
  private final long blockSize;
  private final AtomicLong nextBlockStart = new AtomicLong(1);

  TicketServer(long blockSize) {
    if (blockSize <= 0) {
      throw new IllegalArgumentException("blockSize must be positive: " + blockSize);
    }
    this.blockSize = blockSize;
  }

  IdRange leaseBlock() {
    long start = nextBlockStart.getAndAdd(blockSize);
    return new IdRange(start, start + blockSize - 1);
  }
}

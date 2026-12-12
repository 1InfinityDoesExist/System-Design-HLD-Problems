package com.codivora.education.hldp.scheduler;

import java.util.HashSet;
import java.util.Set;

final class ExecutionLog {
  private final Set<String> executed = new HashSet<>();

  boolean claim(String idempotencyKey) {
    return executed.add(idempotencyKey);
  }
}

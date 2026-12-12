package com.codivora.education.hldp.payment;

enum PaymentState {
  INITIATED,
  AUTHORIZED,
  CAPTURED,
  SETTLED,
  REVERSAL_PENDING,
  REVERSED,
  FAILED,
  REFUNDED
}

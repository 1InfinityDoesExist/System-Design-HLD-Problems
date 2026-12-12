package com.codivora.education.hldp.messaging;

enum ReceiptState {
  SENT("check sent"),
  DELIVERED("check-check delivered"),
  READ("check-check read (blue)");

  private final String label;

  ReceiptState(String label) {
    this.label = label;
  }

  String label() {
    return label;
  }

  boolean isBefore(ReceiptState other) {
    return ordinal() < other.ordinal();
  }
}

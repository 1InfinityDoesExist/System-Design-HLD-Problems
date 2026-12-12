package com.codivora.education.hldp.ridesharing;

record Cell(int x, int y) {
  @Override
  public String toString() {
    return "cell(" + x + "," + y + ")";
  }
}

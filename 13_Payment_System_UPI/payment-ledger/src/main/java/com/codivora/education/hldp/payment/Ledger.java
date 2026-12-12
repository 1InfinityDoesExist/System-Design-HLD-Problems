package com.codivora.education.hldp.payment;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

final class Ledger {
  private final List<LedgerEntry> entries = new ArrayList<>();
  private long nextSeq = 1;

  synchronized long postDouble(
      String txnId, String from, String to, BigDecimal amount, String memo, Long ref) {
    long debitSeq = nextSeq++;
    entries.add(new LedgerEntry(debitSeq, txnId, from, amount.negate(), "DEBIT " + memo, ref));
    entries.add(new LedgerEntry(nextSeq++, txnId, to, amount, "CREDIT " + memo, ref));
    return debitSeq;
  }

  BigDecimal balanceOf(String account) {
    return entries.stream()
        .filter(entry -> entry.account().equals(account))
        .map(LedgerEntry::amount)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  BigDecimal totalBalance() {
    return entries.stream().map(LedgerEntry::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  List<LedgerEntry> entriesForTxn(String txnId) {
    return entries.stream().filter(entry -> entry.txnId().equals(txnId)).toList();
  }

  int size() {
    return entries.size();
  }
}

package com.codivora.education.hldp.payment;

import java.math.BigDecimal;

record LedgerEntry(
    long seq, String txnId, String account, BigDecimal amount, String memo, Long ref) {}

package com.codivora.education.hldp.payment;

record PaymentResult(String txnId, PaymentState state, String message) {}

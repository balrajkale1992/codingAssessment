package com.wex.corporatepayments.service;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExchangeRate(
        String country,
        String currency,
        LocalDate recordDate,
        BigDecimal exchangeRate) {
}

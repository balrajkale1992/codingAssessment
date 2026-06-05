package com.wex.corporatepayments.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ConvertedPurchaseResponse(
        UUID id,
        String description,
        LocalDate transactionDate,
        BigDecimal purchaseAmount,
        String country,
        String currency,
        LocalDate exchangeRateDate,
        BigDecimal exchangeRate,
        BigDecimal convertedAmount) {
}

package com.wex.corporatepayments.api;

import com.wex.corporatepayments.domain.PurchaseTransaction;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PurchaseResponse(
        UUID id,
        String description,
        LocalDate transactionDate,
        BigDecimal purchaseAmount) {

    public static PurchaseResponse from(PurchaseTransaction transaction) {
        return new PurchaseResponse(
                transaction.getId(),
                transaction.getDescription(),
                transaction.getTransactionDate(),
                transaction.getPurchaseAmount());
    }
}

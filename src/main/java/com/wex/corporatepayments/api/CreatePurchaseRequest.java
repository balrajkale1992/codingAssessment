package com.wex.corporatepayments.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CreatePurchaseRequest(
        @NotBlank(message = "description is required")
        @Size(max = 50, message = "description must not exceed 50 characters")
        String description,

        @NotNull(message = "transactionDate is required")
        LocalDate transactionDate,

        @NotNull(message = "purchaseAmount is required")
        @Positive(message = "purchaseAmount must be positive")
        BigDecimal purchaseAmount) {
}

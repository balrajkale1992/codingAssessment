package com.wex.corporatepayments.exception;

import java.util.UUID;

public class PurchaseNotFoundException extends RuntimeException {

    public PurchaseNotFoundException(UUID id) {
        super("Purchase transaction was not found for id " + id);
    }
}

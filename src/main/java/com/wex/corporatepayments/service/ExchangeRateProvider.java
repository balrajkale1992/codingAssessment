package com.wex.corporatepayments.service;

import java.time.LocalDate;
import java.util.Optional;

public interface ExchangeRateProvider {

    Optional<ExchangeRate> findRate(String country, LocalDate purchaseDate);
}

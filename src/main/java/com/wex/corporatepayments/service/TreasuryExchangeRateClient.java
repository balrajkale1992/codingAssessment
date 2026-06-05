package com.wex.corporatepayments.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.wex.corporatepayments.exception.ExternalExchangeRateException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class TreasuryExchangeRateClient implements ExchangeRateProvider {

    private static final String RATE_FIELDS = "record_date,country,currency,exchange_rate";

    private final RestClient treasuryRestClient;

    public TreasuryExchangeRateClient(RestClient treasuryRestClient) {
        this.treasuryRestClient = treasuryRestClient;
    }

    @Override
    public Optional<ExchangeRate> findRate(String country, LocalDate purchaseDate) {
        try {
            TreasuryRatesResponse response = treasuryRestClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v1/accounting/od/rates_of_exchange")
                            .queryParam("fields", RATE_FIELDS)
                            .queryParam("filter", "country:eq:" + country + ",record_date:lte:" + purchaseDate)
                            .queryParam("sort", "-record_date")
                            .queryParam("page[size]", "1")
                            .build())
                    .retrieve()
                    .body(TreasuryRatesResponse.class);

            if (response == null || response.data() == null || response.data().isEmpty()) {
                return Optional.empty();
            }

            TreasuryRateRecord firstRate = response.data().getFirst();
            return Optional.of(new ExchangeRate(
                    firstRate.country(),
                    firstRate.currency(),
                    LocalDate.parse(firstRate.recordDate()),
                    firstRate.exchangeRate()));
        } catch (RestClientException | IllegalArgumentException exception) {
            throw new ExternalExchangeRateException("Treasury exchange rate lookup failed", exception);
        }
    }

    record TreasuryRatesResponse(List<TreasuryRateRecord> data) {
    }

    record TreasuryRateRecord(
            @JsonProperty("record_date") String recordDate,
            String country,
            String currency,
            @JsonProperty("exchange_rate") BigDecimal exchangeRate) {
    }
}

package com.wex.corporatepayments.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "treasury.api")
public record TreasuryApiProperties(
        String baseUrl,
        Duration connectTimeout,
        Duration readTimeout) {

    public TreasuryApiProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://api.fiscaldata.treasury.gov/services/api/fiscal_service";
        }
        if (connectTimeout == null) {
            connectTimeout = Duration.ofSeconds(3);
        }
        if (readTimeout == null) {
            readTimeout = Duration.ofSeconds(5);
        }
    }
}

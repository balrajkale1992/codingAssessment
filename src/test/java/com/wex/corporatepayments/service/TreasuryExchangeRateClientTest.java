package com.wex.corporatepayments.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class TreasuryExchangeRateClientTest {

    private final RestClient.Builder restClientBuilder = RestClient.builder()
            .baseUrl("https://api.fiscaldata.treasury.gov/services/api/fiscal_service");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
    private final TreasuryExchangeRateClient client = new TreasuryExchangeRateClient(restClientBuilder.build());

    @Test
    void requestsLatestRateOnOrBeforePurchaseDateForCountry() {
        server.expect(once(), requestTo(allOf(
                        containsString("/v1/accounting/od/rates_of_exchange"),
                        containsString("page%5Bsize%5D=1"))))
                .andExpect(method(HttpMethod.GET))
                .andExpect(queryParam("fields", "record_date,country,currency,exchange_rate"))
                .andExpect(queryParam("filter", "country:eq:Canada,record_date:lte:2024-01-15"))
                .andExpect(queryParam("sort", "-record_date"))
                .andRespond(withSuccess("""
                        {
                          "data": [
                            {
                              "record_date": "2023-12-31",
                              "country": "Canada",
                              "currency": "Dollar",
                              "exchange_rate": "1.326"
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        var rate = client.findRate("Canada", LocalDate.parse("2024-01-15"));

        assertThat(rate).isPresent();
        assertThat(rate.orElseThrow().country()).isEqualTo("Canada");
        assertThat(rate.orElseThrow().currency()).isEqualTo("Dollar");
        assertThat(rate.orElseThrow().recordDate()).isEqualTo(LocalDate.parse("2023-12-31"));
        assertThat(rate.orElseThrow().exchangeRate()).isEqualByComparingTo("1.326");
        server.verify();
    }

    @Test
    void returnsEmptyWhenTreasuryHasNoData() {
        server.expect(once(), requestTo(containsString("/v1/accounting/od/rates_of_exchange")))
                .andRespond(withSuccess("{\"data\":[]}", MediaType.APPLICATION_JSON));

        assertThat(client.findRate("No Data", LocalDate.parse("2024-01-15"))).isEmpty();
        server.verify();
    }
}

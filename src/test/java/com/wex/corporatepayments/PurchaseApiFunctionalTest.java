package com.wex.corporatepayments;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wex.corporatepayments.repository.PurchaseTransactionRepository;
import com.wex.corporatepayments.service.ExchangeRate;
import com.wex.corporatepayments.service.ExchangeRateProvider;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PurchaseApiFunctionalTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PurchaseTransactionRepository repository;

    @Autowired
    private StubExchangeRateProvider exchangeRateProvider;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        exchangeRateProvider.reset();
    }

    @Test
    void createsAndRetrievesPurchaseTransaction() throws Exception {
        MvcResult createResult = mockMvc.perform(post("/api/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Client dinner",
                                  "transactionDate": "2024-01-15",
                                  "purchaseAmount": 17.999
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern(".*/api/purchases/[0-9a-fA-F-]{36}$")))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.description", is("Client dinner")))
                .andExpect(jsonPath("$.transactionDate", is("2024-01-15")))
                .andExpect(jsonPath("$.purchaseAmount", is(18.00)))
                .andReturn();

        String id = JsonTestSupport.readJson(createResult, "$.id");

        mockMvc.perform(get("/api/purchases/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(id)))
                .andExpect(jsonPath("$.description", is("Client dinner")))
                .andExpect(jsonPath("$.purchaseAmount", is(18.00)));
    }

    @Test
    void rejectsInvalidPurchaseInput() throws Exception {
        mockMvc.perform(post("/api/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "This description is intentionally longer than fifty characters",
                                  "transactionDate": "2024-01-15",
                                  "purchaseAmount": 12.30
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.description",
                        is("description must not exceed 50 characters")));

        mockMvc.perform(post("/api/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Refund",
                                  "transactionDate": "2024-01-15",
                                  "purchaseAmount": -1.00
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.purchaseAmount",
                        is("purchaseAmount must be positive")));

        mockMvc.perform(post("/api/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Bad date",
                                  "transactionDate": "01/15/2024",
                                  "purchaseAmount": 12.30
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsAmountThatRoundsToZero() throws Exception {
        mockMvc.perform(post("/api/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Tiny amount",
                                  "transactionDate": "2024-01-15",
                                  "purchaseAmount": 0.004
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message",
                        is("purchaseAmount must round to a positive amount of at least 0.01")));
    }

    @Test
    void convertsPurchaseUsingEligibleTreasuryRate() throws Exception {
        String id = createPurchase("Conference fee", "2024-01-15", "10.235");
        exchangeRateProvider.put("Canada", LocalDate.parse("2024-01-15"),
                Optional.of(new ExchangeRate(
                        "Canada",
                        "Dollar",
                        LocalDate.parse("2023-12-31"),
                        new BigDecimal("1.326"))));

        mockMvc.perform(get("/api/purchases/{id}/conversion", id)
                        .param("country", "Canada"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(id)))
                .andExpect(jsonPath("$.description", is("Conference fee")))
                .andExpect(jsonPath("$.transactionDate", is("2024-01-15")))
                .andExpect(jsonPath("$.purchaseAmount", is(10.24)))
                .andExpect(jsonPath("$.country", is("Canada")))
                .andExpect(jsonPath("$.currency", is("Dollar")))
                .andExpect(jsonPath("$.exchangeRateDate", is("2023-12-31")))
                .andExpect(jsonPath("$.exchangeRate", is(1.326)))
                .andExpect(jsonPath("$.convertedAmount", is(13.58)));
    }

    @Test
    void rejectsConversionWhenRateIsOlderThanSixMonths() throws Exception {
        String id = createPurchase("Training", "2024-01-15", "100.00");
        exchangeRateProvider.put("Canada", LocalDate.parse("2024-01-15"),
                Optional.of(new ExchangeRate(
                        "Canada",
                        "Dollar",
                        LocalDate.parse("2023-07-14"),
                        new BigDecimal("1.326"))));

        mockMvc.perform(get("/api/purchases/{id}/conversion", id)
                        .param("country", "Canada"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message",
                        is("Purchase cannot be converted to the target currency because no Treasury exchange rate is available within six months on or before the transaction date.")));
    }

    @Test
    void rejectsConversionWhenNoRateExists() throws Exception {
        String id = createPurchase("Training", "2024-01-15", "100.00");
        exchangeRateProvider.put("Unknown", LocalDate.parse("2024-01-15"), Optional.empty());

        mockMvc.perform(get("/api/purchases/{id}/conversion", id)
                        .param("country", "Unknown"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void returnsNotFoundForUnknownPurchase() throws Exception {
        mockMvc.perform(get("/api/purchases/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    private String createPurchase(String description, String transactionDate, String amount) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "%s",
                                  "transactionDate": "%s",
                                  "purchaseAmount": %s
                                }
                                """.formatted(description, transactionDate, amount)))
                .andExpect(status().isCreated())
                .andReturn();

        return JsonTestSupport.readJson(result, "$.id");
    }

    @TestConfiguration
    static class StubExchangeRateConfiguration {

        @Bean
        @Primary
        StubExchangeRateProvider stubExchangeRateProvider() {
            return new StubExchangeRateProvider();
        }
    }

    static class StubExchangeRateProvider implements ExchangeRateProvider {

        private final Map<String, Optional<ExchangeRate>> rates = new ConcurrentHashMap<>();

        @Override
        public Optional<ExchangeRate> findRate(String country, LocalDate purchaseDate) {
            return rates.getOrDefault(key(country, purchaseDate), Optional.empty());
        }

        void put(String country, LocalDate purchaseDate, Optional<ExchangeRate> rate) {
            rates.put(key(country, purchaseDate), rate);
        }

        void reset() {
            rates.clear();
        }

        private String key(String country, LocalDate purchaseDate) {
            return country + "|" + purchaseDate;
        }
    }
}

# Corporate Payments Service

Java/Spring Boot REST service for storing purchase transactions in U.S. dollars and retrieving a stored purchase converted to a country currency using Treasury Reporting Rates of Exchange.

## Requirements Covered

- Store a purchase transaction with description, transaction date, purchase amount, and generated unique identifier.
- Validate description length, valid ISO date input, and positive purchase amount rounded to cents.
- Retrieve a stored purchase converted with the latest Treasury exchange rate on or before the purchase date.
- Reject conversions when no rate exists within six months on or before the purchase date.
- Persist data through JPA with Flyway-managed schema.

## Run Locally

```bash
mvn spring-boot:run
```

The service starts on `http://localhost:8080` and uses a local H2 file database under `./data` by default.

## API

Create a purchase:

```bash
curl -i -X POST http://localhost:8080/api/purchases \
  -H 'Content-Type: application/json' \
  -d '{
    "description": "Client dinner",
    "transactionDate": "2024-01-15",
    "purchaseAmount": 17.999
  }'
```

Retrieve a purchase:

```bash
curl -i http://localhost:8080/api/purchases/{id}
```

Convert a purchase:

```bash
curl -i 'http://localhost:8080/api/purchases/{id}/conversion?country=Canada'
```

Conversion responses include the original purchase details, country, currency, exchange-rate date, exchange rate, and converted amount.

## Configuration

Environment variables:

| Variable | Default |
| --- | --- |
| `SERVER_PORT` | `8080` |
| `SPRING_DATASOURCE_URL` | `jdbc:h2:file:./data/corporate-payments;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH` |
| `SPRING_DATASOURCE_USERNAME` | `sa` |
| `SPRING_DATASOURCE_PASSWORD` | empty |
| `TREASURY_API_BASE_URL` | `https://api.fiscaldata.treasury.gov/services/api/fiscal_service` |
| `TREASURY_API_CONNECT_TIMEOUT` | `3s` |
| `TREASURY_API_READ_TIMEOUT` | `5s` |

## Tests

```bash
mvn test
```

The test suite covers request validation, persistence, purchase retrieval, conversion rounding, six-month conversion rules, missing-rate errors, and Treasury API request parsing.

## Build

```bash
mvn clean package
docker build -t corporate-payments:latest .
```

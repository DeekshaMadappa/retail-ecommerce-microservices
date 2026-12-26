# Retail e-commerce

A Java backend practice project for a small online store. It has product and inventory services and an order persistence foundation. Each service has its own PostgreSQL database.

## Stack

Java 21, Spring Boot, Maven, Spring Data JPA, PostgreSQL, Flyway, Docker Compose, JUnit and Mockito.

## Run locally

Install Java 21, Maven and Docker. From the repository root:

```bash
cp .env.example .env
# Edit .env with local passwords.
set -a
source .env
set +a
docker compose up -d --wait
mvn clean verify
```

In separate terminals, load the .env variables as above and run one service per terminal:

```bash
mvn -pl product-service spring-boot:run
mvn -pl inventory-service spring-boot:run
mvn -pl order-service spring-boot:run
```

Product runs on port 8081 and inventory on 8082. Order runs on port 8083. New orders are stored as PENDING; inventory is not reserved yet.

## Try the APIs

```bash
curl -X POST http://localhost:8081/api/products \
  -H 'Content-Type: application/json' \
  -d '{"sku":"SHIRT-01","name":"Cotton shirt","price":19.99}'
curl http://localhost:8081/api/products?page=0
```

Use the returned product ID instead of 1 below.

```bash
curl -X POST http://localhost:8082/api/inventory/1 \
  -H 'Content-Type: application/json' -d '{"quantity":10}'
curl -X POST http://localhost:8082/api/inventory/1/reserve \
  -H 'Content-Type: application/json' -d '{"quantity":2}'
curl http://localhost:8082/api/inventory/1
```

Remaining stock should be 8. Reserving more than the available stock should return HTTP 409.

## Order API

```bash
curl -i -X POST http://localhost:8083/api/orders \
  -H 'Content-Type: application/json' -d '{"productId":1,"quantity":2}'
# Use the returned order ID in the next request.
curl http://localhost:8083/api/orders/ORDER_ID
```

Creation returns HTTP 201 with a Location header. Invalid input returns 400 and an unknown order ID returns 404. Order creation is not retry-safe yet: repeating POST creates another pending order. Product existence and inventory availability are not checked yet.

## Notes

- Flyway creates the tables. Hibernate checks the schema.
- Inventory checks and subtracts stock in one database update.
- The examples use localhost. The services have no authentication; do not expose their ports publicly.
- Inventory does not check whether a product exists in the product service yet.
- The original POST reserve endpoint is not safe to retry. Use the UUID-based reservation API for order workflows.
- Unit tests cover service behavior using mocked repositories. Product controller tests check validation and conflict responses. Both services use Testcontainers with PostgreSQL for integration tests. Docker must be running for the Maven test suite.

## Retry-safe reservations

Generate a UUID once per reservation and reuse it on retries.

```bash
curl -X PUT http://localhost:8082/api/inventory/1/reservations/550e8400-e29b-41d4-a716-446655440000 \
  -H 'Content-Type: application/json' -d '{"quantity":2}'
curl -X PUT http://localhost:8082/api/inventory/reservations/550e8400-e29b-41d4-a716-446655440000/release
```

The same UUID and quantity will not deduct stock again. Reusing a UUID for different stock or quantity returns 409. Release restores stock once; retrying a released UUID returns the existing released reservation without deducting stock again. A failed reservation rolls back its database record.

## Run tests

From the repository root, with Docker running:

```bash
mvn -pl product-service test
mvn -pl inventory-service test
mvn -pl order-service test
mvn clean verify
```

Product integration tests cover persistence, duplicate SKUs, updates, SKU immutability and pagination. Inventory integration tests cover concurrent stock updates and retry-safe reservations. Testcontainers starts separate temporary databases, so the Compose databases are not needed for these tests. GitHub Actions runs `mvn --batch-mode clean verify` with Java 21 on pushes to feature branches and pull requests.

## Next steps

Retry-safe order creation and inventory reservations, Kafka, Redis, authentication and monitoring.

This is an independent learning project.

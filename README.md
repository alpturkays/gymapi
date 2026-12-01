# Gym billing API

A small Spring Boot service I wrote for this interview. It has two endpoints: log in, and pay an invoice.
Invoices don't have their own endpoint. They come from seed data and are only read and updated by the payment flow.

Java 21, Spring Boot 4, PostgreSQL, Flyway, JJWT.

## Running it

```bash
cp .env.example .env      # set DB_PASSWORD and JWT_SECRET (openssl rand -base64 32)
docker compose up -d      # postgres on localhost:5436
./mvnw spring-boot:run    # app on localhost:8080
./mvnw test               # tests, no database needed
```

Seed users and curl examples are in [docs/api.md](docs/api.md).

## Where the request comes in and where the response goes out

The request to follow is `POST /api/payments`. Paths are relative to `src/main/java/com/virtua/gym/`.

| Step | File and function | What happens |
|---|---|---|
| comes in | `auth/security/AuthInterceptor.java` `preHandle` | checks the Bearer token and puts the user on the request |
| | `payment/controller/PaymentController.java` `createPayment` | validates body and header, checks the role, calls the service |
| | `payment/service/PaymentService.java` `payInvoice` | one transaction: lock the invoice, check the idempotency key, insert the payment, mark the invoice paid |
| | `invoice/repository/InvoiceRepository.java`, `payment/repository/PaymentRepository.java` | the queries |
| goes out | `payment/controller/PaymentController.java` `createPayment` | `201` for a new payment, `200` for a repeated one |
| goes out (errors) | `common/exception/GlobalExceptionHandler.java` | every error becomes a JSON problem response here |

Login is simpler: `auth/controller/AuthController.java` `login` calls `auth/service/AuthService.java` `login`
and returns the token from the controller.

## Docs

| Topic | Where |
|---|---|
| Endpoints, examples, status codes | [docs/api.md](docs/api.md) |
| Diagrams: modules, request flow, transaction, errors, logging | [docs/architecture.md](docs/architecture.md) |
| What I'd do with more time, payment provider, events and outbox | [docs/future-work.md](docs/future-work.md) |

The weak spots I know about are at the end of architecture.md.

# Architecture

Paths are relative to `src/main/java/com/virtua/gym/`.

## Modules

```mermaid
flowchart LR
    subgraph auth
        AuthController --> AuthService --> UserRepository
        AuthInterceptor --> JwtService
    end
    subgraph payment
        PaymentController --> PaymentService --> PaymentRepository
    end
    subgraph invoice
        InvoiceRepository
    end
    PaymentService --> InvoiceRepository
    common["common: GlobalExceptionHandler"]
```

Controller: HTTP only. Service: business rules and the transaction. Repository: queries. Entities keep their own
rules (`Invoice.markPaid`, `Payment.completed`).

I had an `InvoiceService` at first and removed it. It wrapped one query and had its own `@Transactional`, which
made the flow harder to follow.

## POST /api/payments

```mermaid
sequenceDiagram
    participant C as Client
    participant I as AuthInterceptor
    participant PC as PaymentController
    participant PS as PaymentService
    participant DB as Postgres

    C->>I: Bearer token + Idempotency-Key
    I->>I: verify token, put user on request (else 401)
    I->>PC: request
    PC->>PC: validate body and header, role MEMBER (else 400 / 403)
    PC->>PS: payInvoice(userId, invoiceId, key)
    PS->>DB: BEGIN
    PS->>DB: select invoice where id and member_id FOR NO KEY UPDATE
    PS->>DB: select payment where payer_id and key
    PS->>DB: insert payment, update invoice to PAID
    PS->>DB: COMMIT (any exception: ROLLBACK)
    PS-->>PC: payment, replayed?
    PC-->>C: 201 new / 200 + Idempotent-Replayed
```

What `payInvoice` decides:

```mermaid
flowchart TD
    A["lock invoice<br/>where id = ? and member_id = ?"] -->|not found or not yours| E404[404]
    A --> B{key used before?}
    B -->|same invoice| R[200, return stored payment]
    B -->|other invoice| E409a[409]
    B -->|no| P{invoice already paid?}
    P -->|yes| E409b[409]
    P -->|no| S[insert payment, mark invoice paid, 201]
```

- The user id comes from the token and the amount from the invoice, never from the request body.
- The row lock makes parallel requests run one after the other. 5 parallel requests with the same key gave
  one 201, four 200s and one row.
- If the code has a bug, the database still blocks a double payment: unique `(payer_id, idempotency_key)` and
  a partial unique index allowing one `COMPLETED` payment per invoice.
- Queries are derived methods or JPQL with parameters, nothing concatenated, so no SQL injection.

## Errors

```mermaid
flowchart LR
    A["ApiException<br/>401 403 404 409"] --> H[GlobalExceptionHandler]
    B["validation, missing header, bad JSON"] -->|400| H
    D[unique constraint violation] -->|409| H
    U[anything else] -->|500, stack trace to log| H
    H --> J["ProblemDetail JSON<br/>title, status, detail"]
```

No try/catch in controllers. Every error is logged once, in the handler.

## Logging

- INFO: successful payments and replays, ids only
- WARN: expected errors and failed logins (with client IP)
- ERROR: unexpected errors with the stack trace
- never logged: passwords (`LoginRequest.toString` masks it), tokens, email addresses

## Weak spots

- no correlation id per request, 400s aren't logged
- `ApiException` carries an HTTP status, so the service layer knows about HTTP
- the concurrent case is only tested by hand, not with Testcontainers
- demo data is in the `V2` migration, so it would also run in production
- login timing leaks which emails exist, and there's no rate limiting

## What the logs look like

One member mistypes their password, logs in, pays an invoice, retries with the same key, then tries to pay
someone else's invoice. After that, a database outage:

```
WARN  [nio-8080-exec-1] c.v.gym.auth.service.AuthService   : Login failed: wrong password for userId=1, clientIp=203.0.113.7
WARN  [nio-8080-exec-1] c.v.g.c.e.GlobalExceptionHandler   : POST /api/auth/login -> 401: Invalid email or password.
INFO  [nio-8080-exec-2] c.v.gym.auth.service.AuthService   : Login succeeded for userId=1
INFO  [nio-8080-exec-3] c.v.g.p.service.PaymentService     : Payment 1 completed for invoiceId=1 payerId=1
INFO  [nio-8080-exec-4] c.v.g.p.service.PaymentService     : Idempotent replay of payment 1 for invoiceId=1
WARN  [nio-8080-exec-5] c.v.g.c.e.GlobalExceptionHandler   : POST /api/payments -> 404: Invoice not found.
ERROR [nio-8080-exec-6] c.v.g.c.e.GlobalExceptionHandler   : POST /api/payments -> 500: unexpected error
org.springframework.dao.DataAccessResourceFailureException: Unable to acquire JDBC Connection
    at ...
```

No email, password or token appears anywhere.

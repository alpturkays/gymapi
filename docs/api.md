# API

Two endpoints. Everything under `/api` needs a Bearer token, except login.

## Seed data

All users have the password `Password123!`.

| Email | Role | Invoices |
|---|---|---|
| member1@example.com | MEMBER | 1 (49.99 EUR), 2 (25.00 EUR) |
| member2@example.com | MEMBER | 3 (49.99 EUR) |
| admin@example.com | ADMIN | - |

Amounts are stored and returned in cents (`4999` = 49.99).

## POST /api/auth/login

Public.

```bash
curl -s localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"member1@example.com","password":"Password123!"}'
```

```json
{ "accessToken": "eyJhbGciOi...", "tokenType": "Bearer", "expiresInSeconds": 900 }
```

| Status | When |
|---|---|
| 200 | email and password are correct |
| 400 | email or password missing, or email not valid |
| 401 | unknown email or wrong password (same message for both) |

## POST /api/payments

Pays one of the caller's own invoices. Needs a token of a `MEMBER`.

```bash
TOKEN=$(curl -s localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"member1@example.com","password":"Password123!"}' | jq -r .accessToken)

curl -i localhost:8080/api/payments -H 'Content-Type: application/json' \
  -H "Authorization: Bearer $TOKEN" -H 'Idempotency-Key: 3f1c9a2e-0001' \
  -d '{"invoiceId": 1}'
```

```json
{ "id": 1, "invoiceId": 1, "amount": 4999, "currency": "EUR", "status": "COMPLETED", "createdAt": "2026-12-01T18:31:09.295Z" }
```

The body only has `invoiceId`. The amount comes from the invoice and the payer comes from the token.

### Idempotency

The client sends an `Idempotency-Key` header (8 to 64 characters, letters, digits and `-`, a UUID works).
The key belongs to one request. If the same request is sent again, for example after a timeout, the server
doesn't pay again, it returns the payment it already made:

- first call: `201 Created`
- same key, same invoice: `200 OK`, the same payment, and the header `Idempotent-Replayed: true`
- same key, different invoice: `409`, because the key was already used for another request

Keys are stored per user, so two users can't collide with each other.

| Status | When |
|---|---|
| 201 | payment created |
| 200 | same request seen before, stored payment returned |
| 400 | `Idempotency-Key` missing or invalid, or `invoiceId` missing |
| 401 | no token, invalid token or expired token |
| 403 | caller is not a `MEMBER` |
| 404 | invoice doesn't exist or belongs to someone else |
| 409 | invoice already paid, or key already used for a different invoice |

## Errors

Every error has the same JSON shape ([RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem details):

```json
{ "title": "Conflict", "status": 409, "detail": "Invoice is already paid." }
```

A 500 only says "An unexpected error occurred." The details are in the server log.

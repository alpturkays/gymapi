# What I would do with more time

## Small things I left out on purpose

- a correlation id per request (a filter that puts it into the MDC and the response header)
- logging 400s, and JSON logs
- the dummy hash fix for login timing: an unknown email answers in ~6 ms, a wrong password in ~128 ms, so the time leaks which emails exist
- a Testcontainers test for the concurrent payment case
- Dependabot and a CI workflow
- returning which field failed validation
- rate limiting on login (Bucket4j, or at the gateway)

## A real payment provider

Right now a payment is completed immediately because there is no provider. With Stripe or Adyen the call to
the provider happens outside our database transaction, so a customer could be charged without us recording it
(timeout, crash). I'd change the flow to:

1. save the payment as `PENDING` and commit
2. call the provider with the same idempotency key, so a retry doesn't charge twice
3. store the provider's reference on the payment, so support can match it with the customer's receipt
4. move it to `COMPLETED` or `FAILED` when the provider's webhook arrives
5. run a job that picks up payments stuck in `PENDING` and asks the provider for their status

## Events and splitting into services

At the moment this is a modular monolith and the payment does everything in one synchronous call.
The next step would be for the payment to publish a `PaymentCompleted` event and let other parts react to it:
send a receipt email, mark the invoice paid, update reporting. `PaymentService` wouldn't need to know about any
of them.

The catch is that writing to the database and publishing to a broker are two separate systems. If the app
crashes between the two, the event is lost, or it gets sent for a payment that was rolled back. I'd solve that
with an outbox table:

1. in the same transaction as the payment, insert a row into `outbox`
2. a separate process (polling, or CDC with Debezium) publishes those rows to Kafka or RabbitMQ
3. it marks them as sent

This gives at-least-once delivery, so consumers have to handle duplicates, for example by storing the ids of
events they already processed. It's the same idea as the `Idempotency-Key` on the API.

With events in place, splitting into services becomes straightforward: identity (login), billing (invoices),
payment and notification, each with its own database, talking through events. I wouldn't start there though.
For two endpoints, separate services mean more to deploy and monitor and eventual consistency everywhere,
without a real benefit. The modules are already separated by package, so the boundaries exist. I'd split
a part out when it needs to scale on its own or when a separate team owns it.

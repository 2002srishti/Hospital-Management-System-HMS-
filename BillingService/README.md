# Billing payment provider integration

Payment requests require a Spring bean implementing `PaymentGateway` whose `providerCode()` matches the request's `provider`. The adapter must create a provider checkout using the supplied idempotency key and return the provider's real transaction reference and checkout URL. Refund requests use a stable `refund:<payment-id>` idempotency key.

No provider adapter is included in this project. Until one is configured, payment initiation and refund requests return `503 Service Unavailable`; the service does not create mock transactions or claim that a refund was sent. Provider callbacks must use the configured `PAYMENT_WEBHOOK_SECRET` HMAC-SHA256 signature, and must report the same payment amount, currency, provider, and gateway reference.

Successful payment and refund outcomes are finalized from signed callbacks. Invoice amounts are recalculated from successful payments when those callbacks arrive.

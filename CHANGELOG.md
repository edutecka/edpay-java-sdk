## 1.6.9

- Add EDPay account device-approval, explicit email-code alternatives, and hosted email-code resend helpers.
- Align account defaults and QR authorization documentation with the API.

## 1.6.8

- Update EDPay Wallet authorization to generation-aware email/TOTP confirmation; payment creation returns the QR challenge inline when enabled.
- Document hosted checkout wallet code and QR handling.

# Changelog

## 1.6.7

- Add public cancellation for EDPay Wallet challenges in hosted payment and invoice checkout.
- No breaking API changes.

## 1.6.6

- Add challenge status lookup and require the current generation when confirming an EDPay Wallet email code.

- Return EDPay Wallet challenge and QR JSON inline from payment registration when the wallet is active.
- Add EDPay Wallet account/email inputs to private checkout and a challenge-cancel helper; use API-provided expiry and payment status for retry/settlement.

## 1.6.5

- Add buyer-scoped EDPay Wallet challenge and code-confirmation methods for payment and invoice checkouts.
- Keep partner credentials off public wallet authorization requests and require idempotency keys.
- No breaking API changes.

## 1.6.4

- Correct the incoming-payment webhook example: the platform fee is zero and receiver net equals the gross amount.
- Document the public catalog's `logo_url` and unavailable provider-pricing representation.
- No breaking API changes.

## 1.6.3

- Prepare the Maven Central release under `com.edutecka.edpay:edpay-java-sdk`.
- No Java API changes; existing `mz.co.edpay` package names remain available.

## 1.6.2

- Align SDK documentation with the API's private-checkout wait: the provider's 60-second PIN window starts after Master dispatch; the API deadline is 80 seconds from the request, and the SDK transport default is 90 seconds.

## 1.6.1

- Remove the SDK environment selector; matching API key prefixes determine test or live access.
- Keep API requests on the single EDPay API host and update Maven metadata to 1.6.1.
- Wait up to 80 seconds from the API request for M-Pesa/e-Mola private checkout. The provider's separate 60-second PIN window starts after Master dispatch, and dispatch latency consumes the API deadline; SDK transport defaults to 90 seconds.

## 1.6.0

- Add the unified payment parent and child checkout operations for private API, hosted checkout, and link checkout.
- Add opaque-token buyer routes and checkout history on the parent payment.

## 1.5.0

- Improve payment method handling and idempotent payment requests.

## 1.4.0

- Added customers, link checkout under the payment resource, wallets, FX quotes, webhooks, and public API resources.
- Completed payment, checkout, invoice, invoice-series, customer, and webhook methods against the mounted API routes.
- Added validation for list limits and cursor pagination for wallet ledger entries.
- Added method-aware contact presets: eMola validates 9 digits with `86`/`87` and sends national digits; M-Pesa validates `84`/`85` and sends `258` plus national digits. Non-phone and custom gateway values pass through.
- Added explicit `limit` overloads for invoice and invoice-series lists, and normalized method-name separators in phone presets.
- Public payment-method and token-based checkout requests omit partner credentials while preserving idempotency keys on checkout payments.
- Added public support-chat calls, error request metadata, and timestamped webhook verification with a five-minute replay window.

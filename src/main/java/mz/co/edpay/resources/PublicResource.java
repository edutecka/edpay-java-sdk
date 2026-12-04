package mz.co.edpay.resources;

import mz.co.edpay.EDPayClient;

public class PublicResource {
    private final EDPayClient client;
    public PublicResource(EDPayClient client) { this.client = client; }
    public String listPaymentMethods() { return client.sendPublicRequest("GET", "/v1/public/payment-methods", null); }

    /** Starts EDPay Wallet authorization for a hosted payment checkout without partner credentials. */
    public String createCheckoutWalletChallenge(String checkoutToken, String jsonPayload, String idempotencyKey) {
        return client.sendPublicRequest(
            "POST",
            "/v1/payments/checkouts/" + EDPayClient.pathSegment(checkoutToken) + "/edpay-wallet/challenge",
            jsonPayload,
            idempotencyKey
        );
    }

    /** Starts the default account flow: approve the request in the EDPay account. */
    public String createCheckoutWalletDeviceApproval(String checkoutToken, String accountNumber, String idempotencyKey) {
        return createCheckoutWalletChallenge(checkoutToken, accountPayload("device_approval", accountNumber), idempotencyKey);
    }

    /** Starts account confirmation by email; the verified address is never returned. */
    public String createCheckoutWalletEmailCode(String checkoutToken, String accountNumber, String idempotencyKey) {
        return createCheckoutWalletChallenge(checkoutToken, accountPayload("email_code", accountNumber), idempotencyKey);
    }

    /** Starts QR authorization. The QR JSON is returned by this response; render it in the client. */
    public String createCheckoutWalletQrChallenge(String checkoutToken, String idempotencyKey) {
        return createCheckoutWalletChallenge(checkoutToken, "{\"authorization_mode\":\"totp_code\"}", idempotencyKey);
    }

    /** Starts EDPay Wallet authorization for an issued invoice link without partner credentials. */
    public String createInvoiceWalletChallenge(String invoiceLinkId, String jsonPayload, String idempotencyKey) {
        return client.sendPublicRequest(
            "POST",
            "/v1/invoices/checkouts/" + EDPayClient.pathSegment(invoiceLinkId) + "/edpay-wallet/challenge",
            jsonPayload,
            idempotencyKey
        );
    }

    public String createInvoiceWalletDeviceApproval(String invoiceLinkId, String accountNumber, String idempotencyKey) {
        return createInvoiceWalletChallenge(invoiceLinkId, accountPayload("device_approval", accountNumber), idempotencyKey);
    }

    public String createInvoiceWalletEmailCode(String invoiceLinkId, String accountNumber, String idempotencyKey) {
        return createInvoiceWalletChallenge(invoiceLinkId, accountPayload("email_code", accountNumber), idempotencyKey);
    }

    public String createInvoiceWalletQrChallenge(String invoiceLinkId, String idempotencyKey) {
        return createInvoiceWalletChallenge(invoiceLinkId, "{\"authorization_mode\":\"totp_code\"}", idempotencyKey);
    }

    /** Resends the same active email code without rotating its challenge, expiry, or attempt counter. */
    public String resendCheckoutWalletEmailCode(String checkoutToken, String challengeId, int generation, String idempotencyKey) {
        return resendHostedWalletEmailCode("/v1/payments/checkouts/" + EDPayClient.pathSegment(checkoutToken)
            + "/edpay-wallet/challenge/resend", challengeId, generation, idempotencyKey);
    }

    public String resendInvoiceWalletEmailCode(String invoiceLinkId, String challengeId, int generation, String idempotencyKey) {
        return resendHostedWalletEmailCode("/v1/invoices/checkouts/" + EDPayClient.pathSegment(invoiceLinkId)
            + "/edpay-wallet/challenge/resend", challengeId, generation, idempotencyKey);
    }

    private String resendHostedWalletEmailCode(String endpoint, String challengeId, int generation, String idempotencyKey) {
        if (challengeId == null || challengeId.isBlank()) throw new IllegalArgumentException("challengeId is required.");
        if (generation < 1) throw new IllegalArgumentException("generation must be positive.");
        String payload = "{\"challenge_id\":\"" + escapeJson(challengeId) + "\",\"generation\":" + generation + "}";
        return client.sendPublicRequest("POST", endpoint, payload, idempotencyKey);
    }

    private static String accountPayload(String mode, String accountNumber) {
        if (accountNumber == null || !accountNumber.matches("[0-9]{8,16}")) {
            throw new IllegalArgumentException("accountNumber must contain 8 to 16 digits.");
        }
        return "{\"authorization_mode\":\"" + mode + "\",\"account_number\":\"" + accountNumber + "\"}";
    }

    /** Cancels the active challenge for a hosted payment checkout without cancelling its payment. */
    public String cancelCheckoutWalletChallenge(String checkoutToken, String challengeId, int generation, String idempotencyKey) {
        return cancelHostedWalletChallenge(
            "/v1/payments/checkouts/" + EDPayClient.pathSegment(checkoutToken) + "/edpay-wallet/challenge/cancel",
            challengeId,
            generation,
            idempotencyKey
        );
    }

    /** Cancels the active challenge for a hosted invoice checkout without cancelling the invoice. */
    public String cancelInvoiceWalletChallenge(String invoiceLinkId, String challengeId, int generation, String idempotencyKey) {
        return cancelHostedWalletChallenge(
            "/v1/invoices/checkouts/" + EDPayClient.pathSegment(invoiceLinkId) + "/edpay-wallet/challenge/cancel",
            challengeId,
            generation,
            idempotencyKey
        );
    }

    private String cancelHostedWalletChallenge(String endpoint, String challengeId, int generation, String idempotencyKey) {
        if (challengeId == null || challengeId.isBlank()) {
            throw new IllegalArgumentException("challengeId is required.");
        }
        if (generation < 1) {
            throw new IllegalArgumentException("generation must be positive.");
        }
        String jsonPayload = "{\"challenge_id\":\"" + escapeJson(challengeId)
            + "\",\"generation\":" + generation + "}";
        return client.sendPublicRequest("POST", endpoint, jsonPayload, idempotencyKey);
    }

    /** Submits the payer's 8-digit EDPay Wallet panel code; partner credentials are omitted. */
    public String confirmWalletChallengeCode(String challengeId, int generation, String confirmationCode, String idempotencyKey) {
        if (challengeId == null || challengeId.isBlank()) {
            throw new IllegalArgumentException("challengeId is required.");
        }
        if (confirmationCode == null || !confirmationCode.matches("\\d{8}")) {
            throw new IllegalArgumentException("confirmationCode must contain exactly 8 digits.");
        }
        String jsonPayload = "{\"challenge_id\":\"" + escapeJson(challengeId)
            + "\",\"generation\":" + generation
            + ",\"confirmation_code\":\"" + escapeJson(confirmationCode) + "\"}";
        return client.sendPublicRequest("POST", "/v1/payments/edpay-wallet/confirm-code", jsonPayload, idempotencyKey);
    }

    private static String escapeJson(String value) {
        StringBuilder escaped = new StringBuilder();
        for (char character : value.toCharArray()) {
            switch (character) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (character < 0x20) escaped.append(String.format("\\u%04x", (int) character));
                    else escaped.append(character);
                }
            }
        }
        return escaped.toString();
    }

    /** Posts the public support-chat request and returns its server-sent event stream as text. */
    public String supportChat(String jsonPayload) {
        return client.sendPublicRequest("POST", "/v1/public/support/chat", jsonPayload);
    }
}

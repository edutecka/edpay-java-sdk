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

    /** Starts EDPay Wallet authorization for an issued invoice link without partner credentials. */
    public String createInvoiceWalletChallenge(String invoiceLinkId, String jsonPayload, String idempotencyKey) {
        return client.sendPublicRequest(
            "POST",
            "/v1/invoices/checkouts/" + EDPayClient.pathSegment(invoiceLinkId) + "/edpay-wallet/challenge",
            jsonPayload,
            idempotencyKey
        );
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

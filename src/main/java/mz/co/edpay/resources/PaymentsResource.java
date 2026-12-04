package mz.co.edpay.resources;

import mz.co.edpay.EDPayClient;

public class PaymentsResource {
    private final EDPayClient client;
    public PaymentsResource(EDPayClient client) { this.client = client; }

    public String create(String jsonPayload, String idempotencyKey) { return client.sendRequest("POST", "/v1/payments", jsonPayload, idempotencyKey); }
    public String privateCheckout(String paymentId, String jsonPayload, String idempotencyKey) { return client.sendRequest("POST", "/v1/payments/" + EDPayClient.pathSegment(paymentId) + "/private-checkout", jsonPayload, idempotencyKey); }
    /** Start EDPay Wallet account approval on an existing payment. QR challenge data is returned by create(). */
    public String privateCheckoutEdpayWallet(String paymentId, String accountNumber, String idempotencyKey) {
        return privateCheckoutEdpayWallet(paymentId, accountNumber, EdpayWalletAuthorizationMode.DEVICE_APPROVAL, idempotencyKey);
    }
    /** Start EDPay Wallet account approval using an explicit confirmation method. */
    public String privateCheckoutEdpayWallet(String paymentId, String accountNumber, EdpayWalletAuthorizationMode mode, String idempotencyKey) {
        if (accountNumber == null || !accountNumber.matches("[0-9]{8,16}")) {
            throw new IllegalArgumentException("accountNumber must contain 8 to 16 digits.");
        }
        if (mode != EdpayWalletAuthorizationMode.EMAIL_CODE && mode != EdpayWalletAuthorizationMode.DEVICE_APPROVAL) {
            throw new IllegalArgumentException("Account-number confirmation requires DEVICE_APPROVAL or EMAIL_CODE.");
        }
        String payload = "{\"method\":\"edpay_wallet\",\"account_number\":\"" + accountNumber
            + "\",\"authorization_mode\":\"" + mode.apiValue() + "\"}";
        return privateCheckout(paymentId, payload, idempotencyKey);
    }
    /** Cancel a pending wallet challenge; this does not cancel the parent payment. */
    public String cancelEdpayWalletChallenge(String paymentId, String challengeId, int generation, String idempotencyKey) { return client.sendRequest("DELETE", "/v1/payments/" + EDPayClient.pathSegment(paymentId) + "/edpay-wallet-challenges/" + EDPayClient.pathSegment(challengeId), "{\"generation\":" + generation + "}", idempotencyKey); }
    /** Read challenge status and current generation after a reload or retry. */
    public String getEdpayWalletChallenge(String paymentId, String challengeId) { return client.sendRequest("GET", "/v1/payments/" + EDPayClient.pathSegment(paymentId) + "/edpay-wallet-challenges/" + EDPayClient.pathSegment(challengeId), null, null); }
    public String publicCheckout(String paymentId, String jsonPayload, String idempotencyKey) { return client.sendRequest("POST", "/v1/payments/" + EDPayClient.pathSegment(paymentId) + "/public-checkout", jsonPayload, idempotencyKey); }
    public String linkCheckout(String paymentId, String jsonPayload, String idempotencyKey) { return client.sendRequest("POST", "/v1/payments/" + EDPayClient.pathSegment(paymentId) + "/link-checkout", jsonPayload, idempotencyKey); }
    /** Lists executions with their checkout mode and sessions with no submission. */
    public String listCheckouts(String paymentId) { return client.sendRequest("GET", "/v1/payments/" + EDPayClient.pathSegment(paymentId) + "/checkouts", null, null); }
    public String getCheckout(String token) { return client.sendPublicRequest("GET", "/v1/payments/checkouts/" + EDPayClient.pathSegment(token), null); }
    public String submitCheckoutPayment(String token, String jsonPayload, String idempotencyKey) { return client.sendPublicRequest("POST", "/v1/payments/checkouts/" + EDPayClient.pathSegment(token) + "/payment", jsonPayload, idempotencyKey); }
    public String retrieveCheckoutPayment(String token) { return client.sendPublicRequest("GET", "/v1/payments/checkouts/" + EDPayClient.pathSegment(token) + "/payment", null); }
    public String framePolicy(String token) { return client.sendPublicRequest("GET", "/v1/payments/checkouts/" + EDPayClient.pathSegment(token) + "/frame-policy", null); }
    public String list(int limit) { if (limit < 1 || limit > 100) throw new IllegalArgumentException("limit must be between 1 and 100"); return client.sendRequest("GET", "/v1/payments?limit=" + limit, null, null); }
    public String list() { return list(50); }
    public String retrieve(String paymentId) { return client.sendRequest("GET", "/v1/payments/" + EDPayClient.pathSegment(paymentId), null, null); }
    public String events(String paymentId) { return client.sendRequest("GET", "/v1/payments/" + EDPayClient.pathSegment(paymentId) + "/events", null, null); }
}

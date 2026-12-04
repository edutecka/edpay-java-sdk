package mz.co.edpay.resources;

import com.sun.net.httpserver.HttpServer;
import mz.co.edpay.EDPayClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PartnerWalletChallengeTest {
    private HttpServer server;
    private final List<CapturedRequest> requests = new ArrayList<>();
    private EDPayClient client;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requests.add(new CapturedRequest(
                exchange.getRequestMethod(), exchange.getRequestURI().getRawPath(),
                exchange.getRequestHeaders().getFirst("X-EDPay-Public-Key"),
                exchange.getRequestHeaders().getFirst("X-EDPay-Private-Key"),
                exchange.getRequestHeaders().getFirst("Idempotency-Key"),
                new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)
            ));
            byte[] body = "{\"data\":{\"id\":\"pay_123\",\"edpay_wallet\":{\"challenge_id\":\"wpc_123\",\"authorization_mode\":\"totp_code\",\"status\":\"pending\",\"expires_at\":\"2030-01-01T00:00:00Z\",\"expires_in_seconds\":600,\"qr\":{\"type\":\"edpay-wallet-payment\",\"version\":1,\"challenge_id\":\"wpc_123\"}}}}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders("POST".equals(exchange.getRequestMethod()) ? 202 : 200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        client = new EDPayClient.Builder()
            .publicKey("pk_test_" + "a".repeat(24))
            .privateKey("sk_test_" + "b".repeat(64))
            .baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
            .build();
    }

    @AfterEach
    void stopServer() {
        if (server != null) server.stop(0);
    }

    @Test
    void privateCheckoutStartsWalletMethodsAndCancelUsesPartnerAuthentication() {
        String created = client.payments().create(
            "{\"amount_minor\":50000,\"currency\":\"MZN\",\"reference\":\"ORDER-10492\"}", "ORDER-10492-CREATE"
        );
        client.payments().privateCheckout("pay_123", "{\"method\":\"edpay_wallet\"}", "wallet-qr-1");
        client.payments().privateCheckoutEdpayWallet("pay_123", "12345678", "wallet-device-default-1");
        client.payments().privateCheckoutEdpayWallet("pay_123", "12345678", EdpayWalletAuthorizationMode.EMAIL_CODE, "wallet-account-1");
        client.payments().privateCheckoutEdpayWallet("pay_123", "12345678", EdpayWalletAuthorizationMode.DEVICE_APPROVAL, "wallet-device-1");
        client.payments().privateCheckout("pay_123", "{\"method\":\"edpay_wallet\",\"account_number\":\"12345678\",\"authorization_mode\":\"email_code\"}", "wallet-email-1");
        client.payments().getEdpayWalletChallenge("pay_123", "wpc_123");
        client.payments().cancelEdpayWalletChallenge("pay_123", "wpc_123", 2, "wallet-cancel-1");

        assertEquals(8, requests.size());
        assertRequest(requests.get(0), "POST", "/v1/payments", "ORDER-10492-CREATE");
        assertTrue(created.contains("\"type\":\"edpay-wallet-payment\""));
        assertRequest(requests.get(1), "POST", "/v1/payments/pay_123/private-checkout", "wallet-qr-1");
        assertEquals("{\"method\":\"edpay_wallet\"}", requests.get(1).body());
        assertRequest(requests.get(2), "POST", "/v1/payments/pay_123/private-checkout", "wallet-device-default-1");
        assertEquals("{\"method\":\"edpay_wallet\",\"account_number\":\"12345678\",\"authorization_mode\":\"device_approval\"}", requests.get(2).body());
        assertRequest(requests.get(3), "POST", "/v1/payments/pay_123/private-checkout", "wallet-account-1");
        assertEquals("{\"method\":\"edpay_wallet\",\"account_number\":\"12345678\",\"authorization_mode\":\"email_code\"}", requests.get(3).body());
        assertRequest(requests.get(4), "POST", "/v1/payments/pay_123/private-checkout", "wallet-device-1");
        assertEquals("{\"method\":\"edpay_wallet\",\"account_number\":\"12345678\",\"authorization_mode\":\"device_approval\"}", requests.get(4).body());
        assertRequest(requests.get(5), "POST", "/v1/payments/pay_123/private-checkout", "wallet-email-1");
        assertEquals("{\"method\":\"edpay_wallet\",\"account_number\":\"12345678\",\"authorization_mode\":\"email_code\"}", requests.get(5).body());
        assertRequest(requests.get(6), "GET", "/v1/payments/pay_123/edpay-wallet-challenges/wpc_123", null);
        assertRequest(requests.get(7), "DELETE", "/v1/payments/pay_123/edpay-wallet-challenges/wpc_123", "wallet-cancel-1");
        assertEquals("{\"generation\":2}", requests.get(7).body());
    }

    private static void assertRequest(CapturedRequest request, String method, String path, String idempotencyKey) {
        assertEquals(method, request.method());
        assertEquals(path, request.path());
        assertEquals(idempotencyKey, request.idempotencyKey());
        assertTrue(request.publicKey() != null);
        assertTrue(request.privateKey() != null);
    }

    private record CapturedRequest(String method, String path, String publicKey, String privateKey,
                                   String idempotencyKey, String body) {}
}

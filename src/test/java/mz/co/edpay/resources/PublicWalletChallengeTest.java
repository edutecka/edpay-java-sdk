package mz.co.edpay.resources;

import com.sun.net.httpserver.HttpServer;
import mz.co.edpay.EDPayClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PublicWalletChallengeTest {
    private HttpServer server;
    private final List<CapturedRequest> requests = new CopyOnWriteArrayList<>();
    private EDPayClient client;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requests.add(new CapturedRequest(
                exchange.getRequestMethod(),
                exchange.getRequestURI().getRawPath(),
                exchange.getRequestHeaders().getFirst("X-EDPay-Public-Key"),
                exchange.getRequestHeaders().getFirst("X-EDPay-Private-Key"),
                exchange.getRequestHeaders().getFirst("Authorization"),
                exchange.getRequestHeaders().getFirst("Idempotency-Key"),
                new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)
            ));
            byte[] response = "{\"challenge_id\":\"wpc_123\",\"status\":\"pending\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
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
    void paymentInvoiceAndCodeRequestsOmitPartnerCredentials() {
        client.publicCatalog().createCheckoutWalletChallenge(
            "a".repeat(64), "{\"authorization_mode\":\"totp_code\"}", "wallet-payment-1"
        );
        client.publicCatalog().createInvoiceWalletChallenge(
            "plink_" + "b".repeat(32), "{\"authorization_mode\":\"email_code\",\"account_number\":\"12345678\"}", "wallet-invoice-1"
        );
        client.publicCatalog().cancelCheckoutWalletChallenge(
            "a".repeat(64), "wpc_payment", 3, "wallet-cancel-payment-1"
        );
        client.publicCatalog().cancelInvoiceWalletChallenge(
            "plink_" + "b".repeat(32), "wpc_invoice", 4, "wallet-cancel-invoice-1"
        );
        client.publicCatalog().confirmWalletChallengeCode("wpc_123", 2, "12345678", "wallet-code-1");

        assertEquals(5, requests.size());
        assertPublicRequest(requests.get(0), "/v1/payments/checkouts/" + "a".repeat(64) + "/edpay-wallet/challenge", "wallet-payment-1");
        assertEquals("{\"authorization_mode\":\"totp_code\"}", requests.get(0).body());
        assertPublicRequest(requests.get(1), "/v1/invoices/checkouts/plink_" + "b".repeat(32) + "/edpay-wallet/challenge", "wallet-invoice-1");
        assertEquals("{\"authorization_mode\":\"email_code\",\"account_number\":\"12345678\"}", requests.get(1).body());
        assertPublicRequest(requests.get(2), "/v1/payments/checkouts/" + "a".repeat(64) + "/edpay-wallet/challenge/cancel", "wallet-cancel-payment-1");
        assertEquals("{\"challenge_id\":\"wpc_payment\",\"generation\":3}", requests.get(2).body());
        assertPublicRequest(requests.get(3), "/v1/invoices/checkouts/plink_" + "b".repeat(32) + "/edpay-wallet/challenge/cancel", "wallet-cancel-invoice-1");
        assertEquals("{\"challenge_id\":\"wpc_invoice\",\"generation\":4}", requests.get(3).body());
        assertPublicRequest(requests.get(4), "/v1/payments/edpay-wallet/confirm-code", "wallet-code-1");
        assertEquals("{\"challenge_id\":\"wpc_123\",\"generation\":2,\"confirmation_code\":\"12345678\"}", requests.get(4).body());
    }

    @Test
    void accountModesAndResendUseCurrentPublicContracts() {
        client.publicCatalog().createCheckoutWalletDeviceApproval("a".repeat(64), "12345678", "wallet-device");
        client.publicCatalog().createInvoiceWalletEmailCode("plink_" + "b".repeat(32), "12345678", "wallet-email");
        client.publicCatalog().createCheckoutWalletQrChallenge("a".repeat(64), "wallet-qr");
        client.publicCatalog().resendCheckoutWalletEmailCode("a".repeat(64), "wpc_123", 2, "wallet-resend");

        assertPublicRequest(requests.get(0), "/v1/payments/checkouts/" + "a".repeat(64) + "/edpay-wallet/challenge", "wallet-device");
        assertEquals("{\"authorization_mode\":\"device_approval\",\"account_number\":\"12345678\"}", requests.get(0).body());
        assertPublicRequest(requests.get(1), "/v1/invoices/checkouts/plink_" + "b".repeat(32) + "/edpay-wallet/challenge", "wallet-email");
        assertEquals("{\"authorization_mode\":\"email_code\",\"account_number\":\"12345678\"}", requests.get(1).body());
        assertPublicRequest(requests.get(2), "/v1/payments/checkouts/" + "a".repeat(64) + "/edpay-wallet/challenge", "wallet-qr");
        assertEquals("{\"authorization_mode\":\"totp_code\"}", requests.get(2).body());
        assertPublicRequest(requests.get(3), "/v1/payments/checkouts/" + "a".repeat(64) + "/edpay-wallet/challenge/resend", "wallet-resend");
        assertEquals("{\"challenge_id\":\"wpc_123\",\"generation\":2}", requests.get(3).body());
    }

    private static void assertPublicRequest(CapturedRequest request, String path, String idempotencyKey) {
        assertEquals("POST", request.method());
        assertEquals(path, request.path());
        assertEquals(idempotencyKey, request.idempotencyKey());
        assertNull(request.publicKey());
        assertNull(request.privateKey());
        assertNull(request.authorization());
    }

    private record CapturedRequest(
        String method,
        String path,
        String publicKey,
        String privateKey,
        String authorization,
        String idempotencyKey,
        String body
    ) {}
}

package mz.co.edpay.resources;

/** Supported server-to-server account approval choices for EDPay Wallet. */
public enum EdpayWalletAuthorizationMode {
    TOTP_CODE("totp_code"),
    EMAIL_CODE("email_code");

    private final String apiValue;

    EdpayWalletAuthorizationMode(String apiValue) { this.apiValue = apiValue; }

    public String apiValue() { return apiValue; }
}

package com.solecraft.payment.provider;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.solecraft.order.entity.Order;
import com.solecraft.payment.entity.Payment;

/**
 * Payment provider supporting Razorpay Test Mode when credentials are configured,
 * and a deterministic HMAC-SHA256 local mock gateway when credentials are absent.
 */
@Component
public class GatewayPaymentProvider implements PaymentProvider {

    @Value("${app.payment.razorpay.key-id:}")
    private String razorpayKeyId;

    @Value("${app.payment.razorpay.key-secret:}")
    private String razorpayKeySecret;

    @Value("${app.payment.mock-secret:solecraft-local-test-secret-key}")
    private String mockSecret;

    @Override
    public String getProviderName() {
        return hasRazorpayCredentials() ? "RAZORPAY_TEST" : "MOCK_GATEWAY";
    }

    @Override
    public boolean isSimulatedMode() {
        return !hasRazorpayCredentials();
    }

    @Override
    public PaymentGatewayOrder createGatewayOrder(Order order, Payment payment) {
        String prefix = hasRazorpayCredentials() ? "order_rzp_" : "order_mock_";
        String gatewayOrderId = prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 14);

        PaymentGatewayOrder result = new PaymentGatewayOrder();
        result.setProviderName(getProviderName());
        result.setGatewayOrderId(gatewayOrderId);
        result.setAmount(payment.getAmount());
        result.setCurrency(payment.getCurrency());
        result.setSimulatedMode(isSimulatedMode());
        result.setKeyId(hasRazorpayCredentials() ? razorpayKeyId : "mock_key_local");
        return result;
    }

    @Override
    public boolean verifySignature(String gatewayOrderId, String gatewayPaymentId, String signature) {
        if (gatewayOrderId == null || gatewayPaymentId == null || signature == null) {
            return false;
        }
        String expected = computeHmacSha256(gatewayOrderId + "|" + gatewayPaymentId, activeSecret());
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.trim().getBytes(StandardCharsets.UTF_8)
        );
    }

    @Override
    public String generateSignatureForTest(String gatewayOrderId, String gatewayPaymentId) {
        return computeHmacSha256(gatewayOrderId + "|" + gatewayPaymentId, activeSecret());
    }

    private boolean hasRazorpayCredentials() {
        return razorpayKeyId != null && !razorpayKeyId.isBlank()
                && razorpayKeySecret != null && !razorpayKeySecret.isBlank();
    }

    private String activeSecret() {
        return hasRazorpayCredentials() ? razorpayKeySecret : mockSecret;
    }

    private String computeHmacSha256(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(keySpec);
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to compute payment HMAC signature.", ex);
        }
    }
}

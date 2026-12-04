package com.solecraft.payment.provider;

import com.solecraft.order.entity.Order;
import com.solecraft.payment.entity.Payment;

public interface PaymentProvider {

    String getProviderName();

    boolean isSimulatedMode();

    PaymentGatewayOrder createGatewayOrder(Order order, Payment payment);

    boolean verifySignature(String gatewayOrderId, String gatewayPaymentId, String signature);

    String generateSignatureForTest(String gatewayOrderId, String gatewayPaymentId);
}

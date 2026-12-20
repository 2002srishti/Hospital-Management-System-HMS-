package com.chikitsaspace.billingservice.gateway;

import com.chikitsaspace.billingservice.enums.PaymentMethod;
import java.math.BigDecimal;

/** Provider-specific implementation boundary. Implementations must honor the supplied idempotency key. */
public interface PaymentGateway {
    String providerCode();

    PaymentInitiation initiate(String idempotencyKey, BigDecimal amount, String currency, PaymentMethod method);

    void requestRefund(String idempotencyKey, String gatewayReference);

    record PaymentInitiation(String gatewayReference, String checkoutUrl) { }
}

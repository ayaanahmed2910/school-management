package com.school.management.fee.razorpay;

import com.school.management.common.exception.BusinessRuleException;
import com.school.management.common.exception.PaymentGatewayException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

// The ONLY class that talks to Razorpay
@Slf4j
@Component
public class RazorpayClient {

    public static final String CURRENCY = "INR";

    private final RestClient http;
    private final String keyId;
    private final String keySecret;

    public RazorpayClient(@Value("${app.razorpay.base-url}") String baseUrl,
                          @Value("${app.razorpay.key-id}") String keyId,
                          @Value("${app.razorpay.key-secret}") String keySecret) {
        this.keyId = keyId;
        this.keySecret = keySecret;
        // never wait forever when Razorpay is slow
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(factory)
                .defaultHeaders(h -> h.setBasicAuth(keyId, keySecret)).build();
    }

    public String getKeyId() {
        return keyId;
    }

    // Tells Razorpay: "expect this much money". Returns the Razorpay order id (order_...).
    public String createOrder(long amountInPaise, String receipt) {
        requireKeys();
        RazorpayOrder order = call(() -> http.post().uri("/v1/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("amount", amountInPaise, "currency", CURRENCY, "receipt", receipt))
                .retrieve().body(RazorpayOrder.class));
        return order.id();
    }

    // All tries for one order: failed ones too
    public List<RazorpayPayment> paymentsOf(String razorpayOrderId) {
        requireKeys();
        return call(() -> http.get().uri("/v1/orders/{id}/payments", razorpayOrderId)
                .retrieve().body(PaymentList.class)).items();
    }

    // "authorized" money is only reserved. Capture = really take it.
    public RazorpayPayment capture(RazorpayPayment payment) {
        requireKeys();
        return call(() -> http.post().uri("/v1/payments/{id}/capture", payment.id())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("amount", payment.amount(), "currency", payment.currency()))
                .retrieve().body(RazorpayPayment.class));
    }

    // Only Razorpay and we know the secret, so only they can make this signature
    public boolean isSignatureValid(String razorpayOrderId, String razorpayPaymentId, String signature) {
        requireKeys();
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal((razorpayOrderId + "|" + razorpayPaymentId).getBytes(StandardCharsets.UTF_8));
            // isEqual always takes the same time, so nobody can guess the signature letter by letter
            return MessageDigest.isEqual(HexFormat.of().formatHex(expected).getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HmacSHA256 is not available", ex);
        }
    }

    private void requireKeys() {
        if (keyId.isBlank() || keySecret.isBlank()) {
            throw new BusinessRuleException("Online payment is not set up yet. Please pay at the school office.");
        }
    }

    // One place for "Razorpay is down" and "Razorpay said no"
    private <T> T call(Supplier<T> request) {
        try {
            T answer = request.get();
            if (answer == null) {
                throw new RestClientException("Empty answer");
            }
            return answer;
        } catch (RestClientException ex) {
            log.warn("Razorpay call failed", ex);     // the console shows the real reason
            throw new PaymentGatewayException("Razorpay is not answering correctly. Please try again in a few minutes.", ex);
        }
    }

    private record RazorpayOrder(String id) {
    }

    private record PaymentList(List<RazorpayPayment> items) {
    }
}

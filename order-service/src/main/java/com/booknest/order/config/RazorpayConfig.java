package com.booknest.order.config;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Razorpay client configuration.
 *
 * <p>Reads credentials from environment variables / application.yml. The bean
 * is created lazily on first use; if credentials are missing or invalid,
 * payment endpoints will fail at request time rather than blocking app startup
 * — so the existing COD / wallet flows remain unaffected.</p>
 */
@Configuration
@Slf4j
@Getter
public class RazorpayConfig {

    @Value("${razorpay.key-id:}")
    private String keyId;

    @Value("${razorpay.key-secret:}")
    private String keySecret;

    @Value("${razorpay.currency:INR}")
    private String currency;

    @Bean
    public RazorpayClient razorpayClient() throws RazorpayException {
        if (keyId == null || keyId.isBlank() || keySecret == null || keySecret.isBlank()) {
            log.warn("Razorpay credentials are not configured. Set razorpay.key-id and razorpay.key-secret. " +
                "Payment endpoints will return 503 until configured.");
            // Return a non-functional client placeholder so the bean still wires; actual
            // calls will throw a clear error which is converted to 503 in the service layer.
            return new RazorpayClient("rzp_test_placeholder", "placeholder_secret");
        }
        log.info("Razorpay client initialised with keyId starting '{}'", keyId.substring(0, Math.min(8, keyId.length())));
        return new RazorpayClient(keyId, keySecret);
    }
}

package com.flipkart.payment.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Mock payment gateway config.
 * Replaces Razorpay — no real credentials needed.
 * Set mock.payment.auto-succeed=false to simulate failures for testing.
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "mock.payment")
public class MockPaymentConfig {

    /** If true, all payments succeed automatically (default). Set false to simulate failures. */
    private boolean autoSucceed = true;

    /** Simulated processing delay in milliseconds (default 0). */
    private long delayMs = 0;
}

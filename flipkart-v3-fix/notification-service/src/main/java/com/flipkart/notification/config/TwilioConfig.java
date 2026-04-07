package com.flipkart.notification.config;

import com.twilio.Twilio;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * BUG FIX: Original code called Twilio.init() unconditionally.
 * If credentials are blank/missing the service crashes at startup.
 * Now guarded — SMS is silently skipped when Twilio is unconfigured.
 */
@Configuration
@Getter
@Slf4j
public class TwilioConfig {

    @Value("${twilio.account-sid:}")
    private String accountSid;

    @Value("${twilio.auth-token:}")
    private String authToken;

    @Value("${twilio.phone-number:}")
    private String phoneNumber;

    @PostConstruct
    public void init() {
        if (isConfigured()) {
            try {
                Twilio.init(accountSid, authToken);
                log.info("Twilio SMS client initialized successfully.");
            } catch (Exception e) {
                log.warn("Twilio init failed — SMS will be disabled: {}", e.getMessage());
            }
        } else {
            log.warn("Twilio credentials not configured. SMS notifications will be skipped.");
        }
    }

    /** Returns true only when all three credentials are non-blank. */
    public boolean isConfigured() {
        return accountSid  != null && !accountSid.isBlank()
            && authToken   != null && !authToken.isBlank()
            && phoneNumber != null && !phoneNumber.isBlank();
    }
}

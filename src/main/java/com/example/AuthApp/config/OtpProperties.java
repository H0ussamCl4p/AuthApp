package com.example.AuthApp.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "auth.otp")
public class OtpProperties {

    /**
     * Expiry time in minutes for OTP codes (default 15).
     */
    private int expiryMinutes = 15;

    public int getExpiryMinutes() {
        return expiryMinutes;
    }

    public void setExpiryMinutes(int expiryMinutes) {
        this.expiryMinutes = expiryMinutes;
    }
}

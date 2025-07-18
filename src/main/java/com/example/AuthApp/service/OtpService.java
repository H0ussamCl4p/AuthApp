package com.example.AuthApp.service;

import com.example.AuthApp.model.User;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OtpService {

    // Store OTPs in-memory: user email -> OTP details
    private final Map<String, OtpDetails> otpCache = new ConcurrentHashMap<>();

    // OTP validity period in seconds (e.g., 5 minutes)
    private static final long OTP_VALID_DURATION = 5 * 60;

    // Generate a 6-digit numeric OTP, store it with expiration, return OTP
    public String generateOtp(User user) {
        String otp = String.format("%06d", new Random().nextInt(999999));
        Instant expiryTime = Instant.now().plusSeconds(OTP_VALID_DURATION);

        otpCache.put(user.getEmail(), new OtpDetails(otp, expiryTime));
        return otp;
    }

    // Verify if OTP is valid and not expired for a user
    public boolean verifyOtp(User user, String otp) {
        OtpDetails otpDetails = otpCache.get(user.getEmail());

        if (otpDetails == null) {
            return false; // no OTP found
        }

        if (otpDetails.getExpiryTime().isBefore(Instant.now())) {
            otpCache.remove(user.getEmail()); // expired, remove
            return false;
        }

        boolean isValid = otpDetails.getOtp().equals(otp);
        if (isValid) {
            otpCache.remove(user.getEmail()); // OTP used, remove
        }

        return isValid;
    }

    // Simple DTO for OTP and expiry
    private static class OtpDetails {
        private final String otp;
        private final Instant expiryTime;

        public OtpDetails(String otp, Instant expiryTime) {
            this.otp = otp;
            this.expiryTime = expiryTime;
        }

        public String getOtp() {
            return otp;
        }

        public Instant getExpiryTime() {
            return expiryTime;
        }
    }
}

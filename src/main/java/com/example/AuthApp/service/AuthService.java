package com.example.AuthApp.service;

import com.example.AuthApp.config.OtpProperties;
import com.example.AuthApp.dto.*;
import com.example.AuthApp.exception.WrongCurrentPasswordException;
import com.example.AuthApp.model.RefreshToken;
import com.example.AuthApp.model.Role;
import com.example.AuthApp.model.User;
import com.example.AuthApp.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Random;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final OtpProperties otpProperties; // <-- injected config

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       EmailService emailService,
                       JwtService jwtService,
                       RefreshTokenService refreshTokenService,
                       OtpProperties otpProperties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.otpProperties = otpProperties;
    }

    /* =========================
       Registration + Verification
       ========================= */
    public void register(RegisterRequest request) {
        final String username = request.getUsername().trim();
        final String normalizedEmail = normalizeEmail(request.getEmail());

        Optional<User> existingUserOpt = userRepository.findByEmailIgnoreCase(normalizedEmail);
        if (existingUserOpt.isPresent()) {
            User existingUser = existingUserOpt.get();
            if (existingUser.isEnabled()) {
                throw new IllegalStateException("Email already taken");
            } else {
                // Re-issue OTP for unverified account
                String otp = generateOtp();
                existingUser.setOtpCode(otp);
                existingUser.setOtpExpiry(LocalDateTime.now().plusMinutes(otpProperties.getExpiryMinutes()));
                userRepository.save(existingUser);
                emailService.sendOtpEmail(existingUser.getEmail(), otp);
                return;
            }
        }

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalStateException("Username already taken");
        }
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalStateException("Email already taken");
        }
        if (userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new IllegalStateException("Phone number already taken");
        }

        String hashedPassword = passwordEncoder.encode(request.getPassword());
        String otp = generateOtp();

        User user = new User();
        user.setUsername(username);
        user.setEmail(normalizedEmail);
        user.setPassword(hashedPassword);
        user.setPhoneNumber(request.getPhoneNumber());
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setRegion(request.getRegion());
        user.setDepartment(request.getDepartment());
        user.setDateOfBirth(request.getDateOfBirth());
        user.setEnabled(false);
        user.setOtpCode(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(otpProperties.getExpiryMinutes()));
        user.setRole(Role.ROLE_USER);

        userRepository.save(user);
        emailService.sendOtpEmail(user.getEmail(), otp);
    }

    public String verifyOtp(String email, String otp) {
        String normalizedEmail = normalizeEmail(email);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new IllegalStateException("User not found"));

        if (user.isEnabled()) throw new IllegalStateException("User already verified");
        if (user.getOtpCode() == null || !otp.equals(user.getOtpCode())) throw new IllegalStateException("Invalid OTP");
        if (user.getOtpExpiry() == null || user.getOtpExpiry().isBefore(LocalDateTime.now()))
            throw new IllegalStateException("OTP expired");

        user.setEnabled(true);
        user.setOtpCode(null);
        user.setOtpExpiry(null);
        userRepository.save(user);

        emailService.sendHtmlEmail(
                user.getEmail(),
                "Email Verified Successfully",
                "<html><body><p>Hello <b>" + user.getUsername() + "</b>,</p>" +
                        "<p>Your email has been verified successfully. Welcome!</p>" +
                        "<br><p>AuthApp Team</p></body></html>"
        );
        return "Email verified successfully!";
    }

    /* =========================
       Login / Tokens
       ========================= */
    public LoginResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new IllegalStateException("Invalid credentials"));

        if (!user.isEnabled()) throw new IllegalStateException("Email not verified");
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword()))
            throw new IllegalStateException("Invalid credentials");

        String accessToken = jwtService.generateAccessToken(user);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);
        return new LoginResponse(accessToken, refreshToken.getToken());
    }

    public LoginResponse refreshToken(String refreshTokenStr) {
        RefreshToken refreshToken = refreshTokenService.validateRefreshToken(refreshTokenStr);
        User user = refreshToken.getUser();

        String newAccessToken = jwtService.generateAccessToken(user);
        RefreshToken newRefreshToken = refreshTokenService.createRefreshToken(user);

        refreshTokenService.deleteRefreshToken(user); // rotate
        return new LoginResponse(newAccessToken, newRefreshToken.getToken());
    }

    public void logout(String refreshToken) {
        refreshTokenService.deleteByToken(refreshToken);
    }

    /* =========================
       Password Reset (OTP)
       ========================= */
    public void initiatePasswordReset(String email) {
        String normalizedEmail = normalizeEmail(email);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new IllegalStateException("User not found"));

        String otp = generateOtp();
        user.setOtpCode(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(otpProperties.getExpiryMinutes()));
        userRepository.save(user);

        emailService.sendHtmlEmail(
                user.getEmail(),
                "Password Reset OTP",
                "<html><body><p>Use this OTP to reset your password:</p>" +
                        "<h3>" + otp + "</h3>" +
                        "<p>It will expire in " + otpProperties.getExpiryMinutes() + " minutes.</p></body></html>"
        );
    }

    public void resetPassword(ResetPasswordRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new IllegalStateException("User not found"));

        if (user.getOtpCode() == null || !user.getOtpCode().equals(request.getOtp()))
            throw new IllegalStateException("Invalid OTP");
        if (user.getOtpExpiry() == null || user.getOtpExpiry().isBefore(LocalDateTime.now()))
            throw new IllegalStateException("OTP expired");

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setOtpCode(null);
        user.setOtpExpiry(null);
        userRepository.save(user);

        emailService.sendHtmlEmail(
                user.getEmail(),
                "Password Reset Successful",
                "<html><body><p>Your password has been reset successfully.</p></body></html>"
        );
    }

    public void changePassword(User user, ChangePasswordRequest request) {
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new WrongCurrentPasswordException();
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        emailService.sendPasswordChangedNotification(user.getEmail(), user.getUsername());
    }

    /* =========================
       OTP utilities
       ========================= */
    public boolean resendOtp(String email) {
        String normalizedEmail = normalizeEmail(email);
        Optional<User> optionalUser = userRepository.findByEmailIgnoreCase(normalizedEmail);
        if (optionalUser.isEmpty()) return false;

        User user = optionalUser.get();
        String otp = generateOtp();
        user.setOtpCode(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(otpProperties.getExpiryMinutes()));
        userRepository.save(user);

        emailService.sendOtpEmail(user.getEmail(), otp);
        return true;
    }

    private String generateOtp() {
        Random random = new Random();
        int otpInt = 100000 + random.nextInt(900000); // 6-digit OTP
        return String.valueOf(otpInt);
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }
}

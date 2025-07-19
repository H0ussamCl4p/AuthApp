package com.example.AuthApp.service;

import com.example.AuthApp.dto.*;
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

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       EmailService emailService,
                       JwtService jwtService,
                       RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    public void register(RegisterRequest request) {
        Optional<User> existingUserOpt = userRepository.findByEmail(request.getEmail());

        if (existingUserOpt.isPresent()) {
            User existingUser = existingUserOpt.get();
            if (existingUser.isEnabled()) {
                throw new IllegalStateException("Email already taken");
            } else {
                String otp = generateOtp();
                existingUser.setOtpCode(otp);
                existingUser.setOtpExpiry(LocalDateTime.now().plusMinutes(15));
                userRepository.save(existingUser);
                emailService.sendOtpEmail(existingUser.getEmail(), otp);
                return;
            }
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalStateException("Username already taken");
        }

        String hashedPassword = passwordEncoder.encode(request.getPassword());
        String otp = generateOtp();

        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(hashedPassword);
        user.setPhoneNumber(request.getPhoneNumber());
        user.setEnabled(false);
        user.setOtpCode(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(15));
        user.setRole(Role.ROLE_USER); // ✅ Assign default role

        userRepository.save(user);
        emailService.sendOtpEmail(user.getEmail(), otp);
    }

    public String verifyOtp(String email, String otp) {
        Optional<User> optionalUser = userRepository.findByEmail(email);

        if (optionalUser.isEmpty()) {
            throw new IllegalStateException("User not found");
        }

        User user = optionalUser.get();

        if (user.isEnabled()) {
            throw new IllegalStateException("User already verified");
        }

        if (!otp.equals(user.getOtpCode())) {
            throw new IllegalStateException("Invalid OTP");
        }

        if (user.getOtpExpiry().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("OTP expired");
        }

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

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalStateException("Invalid credentials"));

        if (!user.isEnabled()) {
            throw new IllegalStateException("Email not verified");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new IllegalStateException("Invalid credentials");
        }

        String accessToken = jwtService.generateAccessToken(user);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);

        return new LoginResponse(accessToken, refreshToken.getToken());
    }

    public LoginResponse refreshToken(String refreshTokenStr) {
        RefreshToken refreshToken = refreshTokenService.validateRefreshToken(refreshTokenStr);
        User user = refreshToken.getUser();

        String newAccessToken = jwtService.generateAccessToken(user);
        RefreshToken newRefreshToken = refreshTokenService.createRefreshToken(user);

        refreshTokenService.deleteRefreshToken(user);

        return new LoginResponse(newAccessToken, newRefreshToken.getToken());
    }

    public void logout(String refreshToken) {
        refreshTokenService.deleteByToken(refreshToken);
    }

    public void initiatePasswordReset(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("User not found"));

        String otp = generateOtp();
        user.setOtpCode(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(15));
        userRepository.save(user);

        emailService.sendHtmlEmail(
                user.getEmail(),
                "Password Reset OTP",
                "<html><body><p>Use this OTP to reset your password:</p>" +
                        "<h3 style='color:blue;'>" + otp + "</h3>" +
                        "<p>It will expire in 5 minutes.</p></body></html>"
        );

    }

    public void resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalStateException("User not found"));

        if (user.getOtpCode() == null || !user.getOtpCode().equals(request.getOtp())) {
            throw new IllegalStateException("Invalid OTP");
        }

        if (user.getOtpExpiry() == null || user.getOtpExpiry().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("OTP expired");
        }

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
            throw new IllegalArgumentException("Current password is incorrect");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        emailService.sendPasswordChangedNotification(user.getEmail(), user.getUsername());
    }

    private String generateOtp() {
        Random random = new Random();
        int otpInt = 100000 + random.nextInt(900000); // 6-digit OTP
        return String.valueOf(otpInt);
    }

    public boolean resendOtp(String email) {
        Optional<User> optionalUser = userRepository.findByEmail(email);
        if (optionalUser.isEmpty()) return false;

        User user = optionalUser.get();

        String otp = generateOtp();
        user.setOtpCode(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(5));
        userRepository.save(user);

        emailService.sendOtpEmail(user.getEmail(), otp);
        return true;
    }




}

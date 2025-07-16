package com.example.AuthApp.service;

import com.example.AuthApp.dto.LoginRequest;
import com.example.AuthApp.dto.LoginResponse;
import com.example.AuthApp.dto.RegisterRequest;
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

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       EmailService emailService,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.jwtService = jwtService;
    }


    public void register(RegisterRequest request) {
        Optional<User> existingUserOpt = userRepository.findByEmail(request.getEmail());

        if (existingUserOpt.isPresent()) {
            User existingUser = existingUserOpt.get();
            if (existingUser.isEnabled()) {
                throw new IllegalStateException("Email already taken");
            } else {
                // Update OTP and expiry for unverified user
                String otp = generateOtp();
                existingUser.setOtpCode(otp);
                existingUser.setOtpExpiry(LocalDateTime.now().plusMinutes(15));
                userRepository.save(existingUser);
                emailService.sendOtpEmail(existingUser.getEmail(), otp);
                return;
            }
        }

        // Check if username already taken (new user)
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalStateException("Username already taken");
        }

        // Hash password
        String hashedPassword = passwordEncoder.encode(request.getPassword());

        // Generate OTP
        String otp = generateOtp();

        // Create user entity
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(hashedPassword);
        user.setPhoneNumber(request.getPhoneNumber());
        user.setEnabled(false);
        user.setOtpCode(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(15));

        // Save user
        userRepository.save(user);

        // Send OTP email
        emailService.sendOtpEmail(user.getEmail(), otp);
    }

    private String generateOtp() {
        Random random = new Random();
        int otpInt = 100000 + random.nextInt(900000); // 6 digit OTP
        return String.valueOf(otpInt);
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

        // Send confirmation email
        emailService.sendEmail(
                user.getEmail(),
                "Email Verified Successfully",
                "Hello " + user.getUsername() + ", your email has been verified successfully. Welcome!"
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

        // Generate both tokens
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        // ✅ Return both in the response
        return new LoginResponse(accessToken, refreshToken);
    }

    // AuthService.java
    public LoginResponse refreshAccessToken(String refreshToken) {
        String email = jwtService.extractEmail(refreshToken);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("User not found"));

        if (!jwtService.isTokenValid(refreshToken, user)) {
            throw new IllegalStateException("Invalid or expired refresh token");
        }

        String newAccessToken = jwtService.generateAccessToken(user);
        return new LoginResponse(newAccessToken, refreshToken); // Keep same refresh token
    }





}

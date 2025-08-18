package com.example.AuthApp.controller;

import com.example.AuthApp.dto.*;
import com.example.AuthApp.model.User;
import com.example.AuthApp.repository.UserRepository;
import com.example.AuthApp.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final OtpService otpService;
    private final EmailService emailService;
    private final RefreshTokenService refreshTokenService;

    public AuthController(
            AuthService authService,
            UserRepository userRepository,
            JwtService jwtService,
            AuthenticationManager authenticationManager,
            OtpService otpService,
            EmailService emailService,
            RefreshTokenService refreshTokenService
    ) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.otpService = otpService;
        this.emailService = emailService;
        this.refreshTokenService = refreshTokenService;
    }

    /* =========================
       Registration + Email Verification
       ========================= */
    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "Registration received. OTP sent to your email for verification."));
    }

    // Email verification (after register)
    @PostMapping("/verify")
    public ResponseEntity<Map<String, String>> verify(@Valid @RequestBody VerifyRequest request) {
        String message = authService.verifyOtp(request.getEmail(), request.getOtp());
        return ResponseEntity.ok(Map.of("message", message));
    }

    /* =========================
       Login (password) -> issue one-time OTP by email
       Then /verify-otp -> exchange OTP for tokens
       ========================= */
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@Valid @RequestBody AuthRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        // Principal should be your CustomUserDetails (mapped from DB user)
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        User user = userDetails.getUser();

        // Generate and send OTP for 2FA
        String otp = otpService.generateOtp(user);
        emailService.sendOtpEmail(user.getEmail(), otp);

        return ResponseEntity.ok(Map.of(
                "message", "OTP sent to email",
                "email", user.getEmail()
        ));
    }

    // Verify login OTP and return tokens
    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyLoginOtp(@Valid @RequestBody OtpVerificationRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.getEmail())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        if (!otpService.verifyOtp(user, request.getOtp())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid or expired OTP"));
        }

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = refreshTokenService.createRefreshToken(user).getToken();

        return ResponseEntity.ok(new LoginResponse(accessToken, refreshToken));
    }

    /* =========================
       Protected sample endpoint
       ========================= */
    @GetMapping("/protected")
    public String protectedEndpoint() {
        return "Access to protected resource granted!";
    }

    /* =========================
       Refresh tokens
       ========================= */

    // Option A: refresh via Authorization: Bearer <refreshToken>
    @PostMapping("/refresh-token")
    public ResponseEntity<LoginResponse> refreshTokenFromHeader(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
        String refreshToken = authHeader.substring(7);
        LoginResponse rotated = authService.refreshToken(refreshToken); // rotates & returns new pair
        return ResponseEntity.ok(rotated);
    }

    // Option B: refresh via body
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        LoginResponse response = authService.refreshToken(request.getRefreshToken());
        return ResponseEntity.ok(response);
    }

    /* =========================
       Logout (invalidate refresh token)
       ========================= */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(@RequestBody Map<String, String> request) {
        String refreshToken = request.get("refreshToken");
        authService.logout(refreshToken);
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    /* =========================
       Password reset (via OTP)
       ========================= */
    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.initiatePasswordReset(request.getEmail());
        return ResponseEntity.ok(Map.of("message", "OTP sent to your email for password reset."));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(Map.of("message", "Password reset successfully"));
    }

    @PutMapping("/change-password")
    public ResponseEntity<Map<String, Object>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        User user = principal.getUser();
        authService.changePassword(user, request);
        return ResponseEntity.ok(Map.of(
                "message", "Password changed successfully",
                "timestamp", Instant.now().toString()
        ));
    }

    /* =========================
       Role-guarded sample endpoints
       ========================= */
    @PreAuthorize("hasRole('ROOT')")
    @GetMapping("/root-only")
    public ResponseEntity<String> rootEndpoint() {
        return ResponseEntity.ok("Root access granted");
    }

    @PreAuthorize("hasAnyRole('ADMIN','ROOT')")
    @GetMapping("/admin-only")
    public ResponseEntity<String> adminEndpoint() {
        return ResponseEntity.ok("Admin access granted");
    }

    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN','ROOT')")
    @GetMapping("/moderator-only")
    public ResponseEntity<String> moderatorEndpoint() {
        return ResponseEntity.ok("Moderator access granted");
    }

    @PreAuthorize("hasAnyRole('USER','MODERATOR','ADMIN','ROOT')")
    @GetMapping("/user-only")
    public ResponseEntity<String> userEndpoint() {
        return ResponseEntity.ok("User access granted");
    }

    /* =========================
       Resend OTP (registration)
       ========================= */
    @PostMapping("/resend-otp")
    public ResponseEntity<Map<String, String>> resendOtp(@Valid @RequestBody ResendOtpRequest request) {
        boolean success = authService.resendOtp(request.getEmail());
        return success
                ? ResponseEntity.ok(Map.of("message", "OTP resent successfully."))
                : ResponseEntity.badRequest().body(Map.of("error", "User not found or already verified."));
    }
}

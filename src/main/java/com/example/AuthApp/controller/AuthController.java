package com.example.AuthApp.controller;

import com.example.AuthApp.dto.*;
import com.example.AuthApp.model.OtpPurpose;
import com.example.AuthApp.model.User;
import com.example.AuthApp.service.*;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final OtpService otpService;
    private final EmailService emailService;
    private final RefreshTokenService refreshTokenService;
    private final UserService userService;
    private final com.example.AuthApp.repository.UserRepository userRepository;

    public AuthController(
            AuthService authService,
            com.example.AuthApp.repository.UserRepository userRepository,
            JwtService jwtService,
            AuthenticationManager authenticationManager,
            OtpService otpService,
            EmailService emailService,
            RefreshTokenService refreshTokenService,
            UserService userService
    ) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.otpService = otpService;
        this.emailService = emailService;
        this.refreshTokenService = refreshTokenService;
        this.userService = userService;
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

    @PostMapping("/verify")
    public ResponseEntity<Map<String, String>> verify(@Valid @RequestBody VerifyRequest request) {
        String message = authService.verifyOtp(request.getEmail(), request.getOtp());
        return ResponseEntity.ok(Map.of("message", message));
    }

    /* =========================
       Login → OTP only if 2FA enabled
       ========================= */
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody AuthRequest request, HttpServletResponse response) {
        try {
            var auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );
            var user = ((CustomUserDetails) auth.getPrincipal()).getUser();

            if (user.isTwoFactorEnabled()) {
                String otp = otpService.generateOtp(user); // writes twoFactorOtpCode/Expiry
                emailService.sendOtpEmail(user.getEmail(), otp);
                return ResponseEntity.ok(Map.of(
                        "otpRequired", true,
                        "email", user.getEmail(),
                        "message", "OTP sent to email"
                ));
            }

            String access = jwtService.generateAccessToken(user);
            String refresh = refreshTokenService.createRefreshToken(user).getToken();

            setAccessCookie(response, access); // 👈 set HttpOnly cookie

            return ResponseEntity.ok(new LoginResponse(access, refresh));

        } catch (org.springframework.security.core.AuthenticationException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid email or password"));
        }
    }

    /* =========================
       Unified resend-otp with purpose
       ========================= */
    @PostMapping("/resend-otp")
    public ResponseEntity<?> resendOtp(@RequestBody ResendOtpRequest req) {
        var email = req.getEmail();
        var purpose = req.getPurpose() == null ? OtpPurpose.EMAIL_VERIFICATION : req.getPurpose();

        var user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        switch (purpose) {
            case EMAIL_VERIFICATION -> {
                authService.resendOtp(user.getEmail()); // emailOtpCode/emailOtpExpiry
                return ResponseEntity.ok(Map.of(
                        "timestamp", Instant.now().toString(),
                        "message", "Verification OTP resent"
                ));
            }
            case LOGIN_2FA -> {
                if (!user.isTwoFactorEnabled()) {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body(Map.of("error", "2FA not enabled"));
                }
                String otp = otpService.generateOtp(user); // twoFactorOtpCode/Expiry
                emailService.sendOtpEmail(user.getEmail(), otp);
                return ResponseEntity.ok(Map.of(
                        "timestamp", Instant.now().toString(),
                        "message", "Login OTP resent"
                ));
            }
            case PASSWORD_RESET -> {
                authService.initiatePasswordReset(user.getEmail()); // resetOtpCode/Expiry
                return ResponseEntity.ok(Map.of(
                        "timestamp", Instant.now().toString(),
                        "message", "Reset OTP resent"
                ));
            }
        }
        return ResponseEntity.badRequest().build();
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyLoginOtp(@Valid @RequestBody OtpVerificationRequest request,
                                            HttpServletResponse response) {
        User user = userRepository.findByEmailIgnoreCase(request.getEmail())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        if (!otpService.verifyOtp(user, request.getOtp())) { // reads twoFactorOtpCode/Expiry
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid or expired OTP"));
        }

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = refreshTokenService.createRefreshToken(user).getToken();

        setAccessCookie(response, accessToken); // 👈 set HttpOnly cookie

        return ResponseEntity.ok(new LoginResponse(accessToken, refreshToken));
    }

    /* =========================
       Token refresh (two styles)
       ========================= */

    // Authorization: Bearer <refreshToken>
    @PostMapping("/refresh-token")
    public ResponseEntity<LoginResponse> refreshTokenFromHeader(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            HttpServletResponse response) {

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
        String refreshToken = authHeader.substring(7).trim();
        LoginResponse rotated = authService.refreshToken(refreshToken);

        // set new access cookie
        setAccessCookie(response, rotated.getAccessToken());

        return ResponseEntity.ok(rotated);
    }

    // { "refreshToken": "<...>" }
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshRequest request,
                                                 HttpServletResponse response) {
        LoginResponse rotated = authService.refreshToken(request.getRefreshToken());

        // set new access cookie
        setAccessCookie(response, rotated.getAccessToken());

        return ResponseEntity.ok(rotated);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(@Valid @RequestBody RefreshRequest request,
                                                      HttpServletResponse response) {
        authService.logout(request.getRefreshToken());
        clearAccessCookie(response); // 👈 remove cookie
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    /* =========================
       Password reset (OTP)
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
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication required"));
        }
        User user = principal.getUser();
        authService.changePassword(user, request);
        return ResponseEntity.ok(Map.of(
                "message", "Password changed successfully",
                "timestamp", Instant.now().toString()
        ));
    }

    /* =========================
       2FA toggle for current user
       ========================= */
    @PutMapping("/me/two-factor")
    public ResponseEntity<Map<String, String>> updateTwoFactor(
            @RequestBody TwoFactorRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication required"));
        }
        User current = principal.getUser();
        userService.updateTwoFactor(current, request.isEnabled());
        return ResponseEntity.ok(Map.of(
                "message", request.isEnabled()
                        ? "Two-factor authentication enabled"
                        : "Two-factor authentication disabled"
        ));
    }

    /* =========================
       Sample protected + role-guarded endpoints
       ========================= */
    @GetMapping("/protected")
    public String protectedEndpoint() {
        return "Access to protected resource granted!";
    }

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
       Cookie helpers
       ========================= */
    private void setAccessCookie(HttpServletResponse response, String jwt) {
        // In production behind HTTPS, set .secure(true) and consider SameSite=None if needed
        ResponseCookie cookie = ResponseCookie.from("access_token", jwt)
                .httpOnly(true)
                .secure(false)          // true in prod (HTTPS)
                .sameSite("Lax")        // works for http://localhost:3000 -> 8080
                .path("/")
                .maxAge(Duration.ofDays(7))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearAccessCookie(HttpServletResponse response) {
        ResponseCookie cleared = ResponseCookie.from("access_token", "")
                .httpOnly(true)
                .secure(false)          // true in prod (HTTPS)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cleared.toString());
    }
}

package com.example.AuthApp.controller;

import com.example.AuthApp.dto.*;
import com.example.AuthApp.model.OtpPurpose;
import com.example.AuthApp.model.User;
import com.example.AuthApp.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.*;

import java.nio.file.AccessDeniedException;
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
    private final ModeratorService moderatorService;
    private final com.example.AuthApp.repository.UserRepository userRepository;

    public AuthController(
            AuthService authService,
            com.example.AuthApp.repository.UserRepository userRepository,
            JwtService jwtService,
            AuthenticationManager authenticationManager,
            OtpService otpService,
            EmailService emailService,
            RefreshTokenService refreshTokenService,
            UserService userService,
            ModeratorService moderatorService
    ) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.otpService = otpService;
        this.emailService = emailService;
        this.refreshTokenService = refreshTokenService;
        this.userService = userService;
        this.moderatorService = moderatorService;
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
    public ResponseEntity<?> login(@Valid @RequestBody AuthRequest request) {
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
    public ResponseEntity<?> verifyLoginOtp(@Valid @RequestBody OtpVerificationRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.getEmail())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        if (!otpService.verifyOtp(user, request.getOtp())) { // reads twoFactorOtpCode/Expiry
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid or expired OTP"));
        }

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = refreshTokenService.createRefreshToken(user).getToken();
        return ResponseEntity.ok(new LoginResponse(accessToken, refreshToken));
    }

    /* =========================
       Token refresh (two styles)
       ========================= */

    // Authorization: Bearer <refreshToken>
    @PostMapping("/refresh-token")
    public ResponseEntity<LoginResponse> refreshTokenFromHeader(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
        String refreshToken = authHeader.substring(7).trim();
        LoginResponse rotated = authService.refreshToken(refreshToken);
        return ResponseEntity.ok(rotated);
    }

    // { "refreshToken": "<...>" }
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(authService.refreshToken(request.getRefreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.getRefreshToken());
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
       Moderator endpoints (ROLE_USER targets only)
       ========================= */

    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN','ROOT')")
    @GetMapping("/moderator/users")
    public ResponseEntity<?> listUsersForModerator(
            @RequestParam(defaultValue = "username") String sortBy,
            @RequestParam(defaultValue = "asc") String direction
    ) {
        return ResponseEntity.ok(moderatorService.getUsersOnlySorted(sortBy, direction));
    }

    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN','ROOT')")
    @PostMapping("/moderator/users")
    public ResponseEntity<?> createUserByModerator(@Valid @RequestBody CreateUserRequest request) {
        moderatorService.createUserByModerator(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "User created"));
    }

    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN','ROOT')")
    @PutMapping("/moderator/users/{email}")
    public ResponseEntity<?> updateUserAsModerator(
            @PathVariable String email,
            @Valid @RequestBody UpdateProfileRequest request
    ) throws AccessDeniedException { // Option B: declare the checked exception
        moderatorService.updateUserIfRoleUser(email, request);
        return ResponseEntity.ok(Map.of("message", "User updated"));
    }

    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN','ROOT')")
    @DeleteMapping("/moderator/users/{email}")
    public ResponseEntity<?> deleteUserAsModerator(@PathVariable String email)
            throws AccessDeniedException { // Option B: declare the checked exception
        moderatorService.deleteUserIfRoleUser(email);
        return ResponseEntity.noContent().build();
    }
}

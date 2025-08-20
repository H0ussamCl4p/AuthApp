package com.example.AuthApp.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "users",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_users_username", columnNames = "username"),
                @UniqueConstraint(name = "uk_users_email", columnNames = "email"),
                @UniqueConstraint(name = "uk_users_phone", columnNames = "phone_number")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 255)
    private String email;

    // Hashed password
    @Column(nullable = false, length = 255)
    private String password;

    @Column(name = "phone_number", nullable = false, length = 20)
    private String phoneNumber;

    @Column(nullable = false, length = 100)
    private String firstName;

    @Column(nullable = false, length = 100)
    private String lastName;

    @Column(nullable = false, length = 120)
    private String region;

    @Column(nullable = false, length = 120)
    private String department;

    @Column(nullable = false)
    private LocalDate dateOfBirth;

    // Email/OTP verification for account activation
    @Column(nullable = false)
    private boolean enabled = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Role role = Role.ROLE_USER;

    // 🔐 Optional 2FA (off by default)
    @Column(name = "two_factor_enabled", nullable = false)
    private boolean twoFactorEnabled = false;

    // Email verification
    private String emailOtpCode;
    private LocalDateTime emailOtpExpiry;

    // 2FA after login
    private String twoFactorOtpCode;
    private LocalDateTime twoFactorOtpExpiry;

    // Password reset
    private String resetOtpCode;
    private LocalDateTime resetOtpExpiry;

    // 🔄 Refresh tokens (cascade delete + orphan removal)
    @OneToMany(mappedBy = "user", cascade = CascadeType.REMOVE, orphanRemoval = true)
    @JsonIgnore
    @ToString.Exclude
    private List<RefreshToken> refreshTokens = new ArrayList<>();
}

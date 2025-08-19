package com.example.AuthApp.service;

import com.example.AuthApp.dto.UpdateProfileRequest;
import com.example.AuthApp.dto.UserProfileDto;
import com.example.AuthApp.dto.CreateUserRequest;
import com.example.AuthApp.model.Role;
import com.example.AuthApp.model.User;
import com.example.AuthApp.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.file.AccessDeniedException;
import java.time.LocalDate;
import java.util.Objects;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /* =========================
       Read profile
       ========================= */
    public UserProfileDto getUserProfile(String email) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        return new UserProfileDto(
                user.getUsername(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getFirstName(),
                user.getLastName(),
                user.getRegion(),
                user.getDepartment(),
                user.getDateOfBirth(),
                user.getRole(),
                user.isTwoFactorEnabled()
        );
    }

    /* =========================
       Update profile (self or admin)
       ========================= */
    public void updateUserProfile(String email, UpdateProfileRequest request) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // username (check uniqueness if changed)
        if (notBlank(request.getUsername())) {
            String newUsername = request.getUsername().trim();
            if (!newUsername.equalsIgnoreCase(user.getUsername())
                    && userRepository.existsByUsernameIgnoreCase(newUsername)) {
                throw new IllegalArgumentException("Username already exists");
            }
            user.setUsername(newUsername);
        }

        // phone (check uniqueness if changed)
        if (notBlank(request.getPhoneNumber())) {
            String newPhone = request.getPhoneNumber();
            if (!newPhone.equals(user.getPhoneNumber())
                    && userRepository.existsByPhoneNumber(newPhone)) {
                throw new IllegalArgumentException("Phone number already exists");
            }
            user.setPhoneNumber(newPhone);
        }

        // other optional profile fields
        if (notBlank(request.getFirstName()))   user.setFirstName(request.getFirstName());
        if (notBlank(request.getLastName()))    user.setLastName(request.getLastName());
        if (notBlank(request.getRegion()))      user.setRegion(request.getRegion());
        if (notBlank(request.getDepartment()))  user.setDepartment(request.getDepartment());
        if (request.getDateOfBirth() != null)   user.setDateOfBirth(request.getDateOfBirth());

        userRepository.save(user);
    }

    /* =========================
       Update only if target user has ROLE_USER
       (for moderators editing regular users)
       ========================= */
    public void updateUserIfRoleUser(String email, UpdateProfileRequest request) throws AccessDeniedException {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getRole() != Role.ROLE_USER) {
            throw new AccessDeniedException("Cannot modify users with higher roles");
        }

        // same logic as updateUserProfile
        if (notBlank(request.getUsername())) {
            String newUsername = request.getUsername().trim();
            if (!newUsername.equalsIgnoreCase(user.getUsername())
                    && userRepository.existsByUsernameIgnoreCase(newUsername)) {
                throw new IllegalArgumentException("Username already exists");
            }
            user.setUsername(newUsername);
        }

        if (notBlank(request.getPhoneNumber())) {
            String newPhone = request.getPhoneNumber();
            if (!newPhone.equals(user.getPhoneNumber())
                    && userRepository.existsByPhoneNumber(newPhone)) {
                throw new IllegalArgumentException("Phone number already exists");
            }
            user.setPhoneNumber(newPhone);
        }

        if (notBlank(request.getFirstName()))   user.setFirstName(request.getFirstName());
        if (notBlank(request.getLastName()))    user.setLastName(request.getLastName());
        if (notBlank(request.getRegion()))      user.setRegion(request.getRegion());
        if (notBlank(request.getDepartment()))  user.setDepartment(request.getDepartment());
        if (request.getDateOfBirth() != null)   user.setDateOfBirth(request.getDateOfBirth());

        userRepository.save(user);
    }

    /* =========================
       Create (by Moderator) → forced ROLE_USER
       ========================= */
    public void createUserByModerator(CreateUserRequest request) {
        final String username = requireNotBlank(request.getUsername(), "Username is required").trim();
        final String email = normalizeEmail(requireNotBlank(request.getEmail(), "Email is required"));
        final String rawPassword = requireNotBlank(request.getPassword(), "Password is required");

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Email already exists");
        }
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (notBlank(request.getPhoneNumber()) && userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new IllegalArgumentException("Phone number already exists");
        }

        // Required profile fields to satisfy @Column(nullable=false)
        String firstName  = requireNotBlank(request.getFirstName(), "First name is required");
        String lastName   = requireNotBlank(request.getLastName(), "Last name is required");
        String region     = requireNotBlank(request.getRegion(), "Region is required");
        String department = requireNotBlank(request.getDepartment(), "Department is required");
        java.time.LocalDate dob = Objects.requireNonNull(request.getDateOfBirth(), "Date of birth is required");

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPhoneNumber(request.getPhoneNumber());
        user.setPassword(passwordEncoder.encode(rawPassword));

        // profile fields (required)
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setRegion(region);
        user.setDepartment(department);
        user.setDateOfBirth(dob);

        // Moderator can only create ROLE_USER
        user.setRole(Role.ROLE_USER);
        user.setEnabled(true);        // created active; switch policy if you want email verification
        user.setTwoFactorEnabled(false);

        // DO NOT touch any OTP fields here (email/twoFactor/reset)

        userRepository.save(user);
    }

    /* =========================
       Delete only if target user has ROLE_USER
       ========================= */
    public void deleteUserIfRoleUser(String email) throws AccessDeniedException {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getRole() != Role.ROLE_USER) {
            throw new AccessDeniedException("Cannot delete users with higher roles");
        }

        userRepository.delete(user);
    }

    /* =========================
       Two-factor toggle (for current user)
       ========================= */
    public void updateTwoFactor(User user, boolean enabled) {
        user.setTwoFactorEnabled(enabled);

        // If turning 2FA off, clear any leftover 2FA OTP state
        if (!enabled) {
            user.setTwoFactorOtpCode(null);
            user.setTwoFactorOtpExpiry(null);
        }

        userRepository.save(user);
    }

    /* =========================
       Helpers
       ========================= */
    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private static String requireNotBlank(String s, String message) {
        if (s == null || s.isBlank()) throw new IllegalArgumentException(message);
        return s;
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }
}

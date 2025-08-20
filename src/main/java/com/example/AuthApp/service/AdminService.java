package com.example.AuthApp.service;

import com.example.AuthApp.dto.CreateUserRequest;
import com.example.AuthApp.dto.UpdateProfileRequest;
import com.example.AuthApp.dto.UserProfileDto;
import com.example.AuthApp.model.Role;
import com.example.AuthApp.model.User;
import com.example.AuthApp.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AdminService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "username","email","phoneNumber","firstName","lastName",
            "region","department","dateOfBirth","role","enabled","twoFactorEnabled"
    );

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /* =========================
       List users (ROLE_USER only) with safe sorting
       ========================= */
    public Map<String, Object> getAllUsersSorted(String sortBy, String direction) {
        String safeSortBy = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "username";
        Sort sort = "desc".equalsIgnoreCase(direction)
                ? Sort.by(safeSortBy).descending()
                : Sort.by(safeSortBy).ascending();

        List<User> filteredUsers = userRepository.findAll(sort).stream()
                .filter(u -> u.getRole() == Role.ROLE_USER)
                .toList();

        List<UserProfileDto> userDtos = filteredUsers.stream()
                .map(this::toProfileDto)
                .collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("totalUsers", userDtos.size());
        result.put("users", userDtos);
        return result;
    }

    /* =========================
       Create user (forced ROLE_USER)
       ========================= */
    @Transactional
    public void createUser(CreateUserRequest request) {
        final String username    = requireNotBlank(request.getUsername(), "Username is required").trim();
        final String email       = normalizeEmail(requireNotBlank(request.getEmail(), "Email is required"));
        final String rawPassword = requireNotBlank(request.getPassword(), "Password is required");

        // Uniqueness checks
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Email already exists");
        }
        if (notBlank(request.getPhoneNumber()) && userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new IllegalArgumentException("Phone number already exists");
        }

        // Required profile fields to satisfy @Column(nullable=false)
        String firstName   = requireNotBlank(request.getFirstName(), "First name is required");
        String lastName    = requireNotBlank(request.getLastName(), "Last name is required");
        String region      = requireNotBlank(request.getRegion(), "Region is required");
        String department  = requireNotBlank(request.getDepartment(), "Department is required");
        LocalDate dob      = Objects.requireNonNull(request.getDateOfBirth(), "Date of birth is required");

        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPhoneNumber(request.getPhoneNumber());
        u.setPassword(passwordEncoder.encode(rawPassword));

        // Required profile fields
        u.setFirstName(firstName);
        u.setLastName(lastName);
        u.setRegion(region);
        u.setDepartment(department);
        u.setDateOfBirth(dob);

        // Admin can only create ROLE_USER (ignore any role in request)
        u.setRole(Role.ROLE_USER);

        // Enabled by default; adjust if you want email verification
        u.setEnabled(true);
        u.setTwoFactorEnabled(false);

        userRepository.save(u);
    }

    /* =========================
       Update user profile (ROLE_USER only)
       ========================= */
    @Transactional
    public void updateUserProfile(String email, UpdateProfileRequest request) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Admin may only modify ROLE_USER accounts
        if (user.getRole() != Role.ROLE_USER) {
            throw new IllegalArgumentException("Cannot modify user with role: " + user.getRole());
        }

        // username (ensure uniqueness if changed)
        if (notBlank(request.getUsername())) {
            String newUsername = request.getUsername().trim();
            if (!newUsername.equalsIgnoreCase(user.getUsername())
                    && userRepository.existsByUsernameIgnoreCase(newUsername)) {
                throw new IllegalArgumentException("Username already exists");
            }
            user.setUsername(newUsername);
        }

        // phone (ensure uniqueness if changed)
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
       Update user role (only to ROLE_USER)
       ========================= */
    @Transactional
    public void updateUserRole(String email, Role newRole) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Admin cannot elevate or assign non-USER roles
        if (newRole != Role.ROLE_USER) {
            throw new IllegalArgumentException("Admin can only assign role USER");
        }

        user.setRole(Role.ROLE_USER);
        userRepository.save(user);
    }

    /* =========================
       Delete user (ROLE_USER only)
       ========================= */
    @Transactional
    public void deleteUser(String email) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getRole() != Role.ROLE_USER) {
            throw new IllegalArgumentException("Cannot delete user with role: " + user.getRole());
        }

        userRepository.delete(user);
    }

    /* =========================
       Helpers
       ========================= */
    private UserProfileDto toProfileDto(User u) {
        return new UserProfileDto(
                u.getUsername(),
                u.getEmail(),
                u.getPhoneNumber(),
                u.getFirstName(),
                u.getLastName(),
                u.getRegion(),
                u.getDepartment(),
                u.getDateOfBirth(),
                u.getRole(),
                u.isTwoFactorEnabled()
        );
    }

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

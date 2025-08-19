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

import java.nio.file.AccessDeniedException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ModeratorService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "username","email","phoneNumber","firstName","lastName",
            "region","department","dateOfBirth","enabled","twoFactorEnabled"
    );

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public ModeratorService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /* =========================
       List only ROLE_USER with safe sorting
       ========================= */
    public Map<String, Object> getUsersOnlySorted(String sortBy, String direction) {
        String safeSort = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "username";
        Sort sort = "desc".equalsIgnoreCase(direction)
                ? Sort.by(safeSort).descending()
                : Sort.by(safeSort).ascending();

        List<User> roleUserList = userRepository.findAll(sort).stream()
                .filter(u -> u.getRole() == Role.ROLE_USER)
                .toList();

        List<UserProfileDto> userDtos = roleUserList.stream()
                .map(this::toProfileDto)
                .collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("totalUsers", userDtos.size());
        result.put("users", userDtos);
        return result;
    }

    /* =========================
       Update user if target has ROLE_USER
       ========================= */
    public void updateUserIfRoleUser(String email, UpdateProfileRequest request) throws AccessDeniedException {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getRole() != Role.ROLE_USER) {
            throw new AccessDeniedException("Cannot modify users with higher roles");
        }

        // Username (enforce uniqueness if changed)
        if (notBlank(request.getUsername())) {
            String newUsername = request.getUsername().trim();
            if (!newUsername.equalsIgnoreCase(user.getUsername())
                    && userRepository.existsByUsernameIgnoreCase(newUsername)) {
                throw new IllegalArgumentException("Username already exists");
            }
            user.setUsername(newUsername);
        }

        // Phone (enforce uniqueness if changed)
        if (notBlank(request.getPhoneNumber())) {
            String newPhone = request.getPhoneNumber();
            if (!newPhone.equals(user.getPhoneNumber())
                    && userRepository.existsByPhoneNumber(newPhone)) {
                throw new IllegalArgumentException("Phone number already exists");
            }
            user.setPhoneNumber(newPhone);
        }

        // Other optional profile fields
        if (notBlank(request.getFirstName()))   user.setFirstName(request.getFirstName());
        if (notBlank(request.getLastName()))    user.setLastName(request.getLastName());
        if (notBlank(request.getRegion()))      user.setRegion(request.getRegion());
        if (notBlank(request.getDepartment()))  user.setDepartment(request.getDepartment());
        if (request.getDateOfBirth() != null)   user.setDateOfBirth(request.getDateOfBirth());

        userRepository.save(user);
    }

    /* =========================
       Delete user if target has ROLE_USER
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
       Create user (forced ROLE_USER)
       ========================= */
    public void createUserByModerator(CreateUserRequest request) {
        final String username   = requireNotBlank(request.getUsername(), "Username is required").trim();
        final String normEmail  = normalizeEmail(requireNotBlank(request.getEmail(), "Email is required"));
        final String password   = requireNotBlank(request.getPassword(), "Password is required");
        final String phone      = requireNotBlank(request.getPhoneNumber(), "Phone number is required");
        final String firstName  = requireNotBlank(request.getFirstName(), "First name is required");
        final String lastName   = requireNotBlank(request.getLastName(), "Last name is required");
        final String region     = requireNotBlank(request.getRegion(), "Region is required");
        final String department = requireNotBlank(request.getDepartment(), "Department is required");
        final LocalDate dob     = Objects.requireNonNull(request.getDateOfBirth(), "Date of birth is required");

        if (userRepository.existsByEmailIgnoreCase(normEmail)) {
            throw new IllegalArgumentException("Email already exists");
        }
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepository.existsByPhoneNumber(phone)) {
            throw new IllegalArgumentException("Phone number already exists");
        }

        User u = new User();
        u.setUsername(username);
        u.setEmail(normEmail);
        u.setPhoneNumber(phone);
        u.setPassword(passwordEncoder.encode(password));

        // Required profile fields
        u.setFirstName(firstName);
        u.setLastName(lastName);
        u.setRegion(region);
        u.setDepartment(department);
        u.setDateOfBirth(dob);

        // Moderator can only create ROLE_USER
        u.setRole(Role.ROLE_USER);
        u.setEnabled(true);          // set to false + email verification if your policy requires it
        u.setTwoFactorEnabled(false);

        // DO NOT touch any OTP fields here (email/twoFactor/reset)

        userRepository.save(u);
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

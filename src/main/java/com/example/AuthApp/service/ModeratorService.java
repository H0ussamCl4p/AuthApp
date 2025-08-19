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

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ModeratorService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "username","email","phoneNumber","firstName","lastName",
            "region","department","dateOfBirth","enabled"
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
    public void updateUserIfRoleUser(String email, UpdateProfileRequest request) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getRole() != Role.ROLE_USER) {
            throw new RuntimeException("Access Denied: Cannot modify users with higher roles");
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
    public void deleteUserIfRoleUser(String email) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getRole() != Role.ROLE_USER) {
            throw new RuntimeException("Access Denied: Cannot delete users with higher roles");
        }

        userRepository.delete(user);
    }

    /* =========================
       Create user (forced ROLE_USER)
       ========================= */
    public void createUserByModerator(CreateUserRequest request) {
        final String username = request.getUsername().trim();
        final String normEmail = normalizeEmail(request.getEmail());

        if (userRepository.existsByEmailIgnoreCase(normEmail)) {
            throw new IllegalArgumentException("Email already exists");
        }
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (request.getPhoneNumber() != null && userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new IllegalArgumentException("Phone number already exists");
        }

        User u = new User();
        u.setUsername(username);
        u.setEmail(normEmail);
        u.setPhoneNumber(request.getPhoneNumber());
        u.setPassword(passwordEncoder.encode(request.getPassword()));

        // Extended profile (optional)
        u.setFirstName(request.getFirstName());
        u.setLastName(request.getLastName());
        u.setRegion(request.getRegion());
        u.setDepartment(request.getDepartment());
        u.setDateOfBirth(request.getDateOfBirth());

        // Moderator can only create ROLE_USER
        u.setRole(Role.ROLE_USER);
        u.setEnabled(true);     // set to false + OTP if you require verification
        u.setOtpCode(null);
        u.setOtpExpiry(null);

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
        // If your UserProfileDto constructor differs, adjust accordingly.
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }
}

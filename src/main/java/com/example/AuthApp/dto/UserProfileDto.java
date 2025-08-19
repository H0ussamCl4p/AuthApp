package com.example.AuthApp.dto;

import com.example.AuthApp.model.Role;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserProfileDto {
    private String username;
    private String email;
    private String phoneNumber;
    private String firstName;
    private String lastName;
    private String region;
    private String department;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy") // e.g., "10-05-1990"
    private LocalDate dateOfBirth;

    private Role role;

    // ✅ Add this flag so the profile shows 2FA status
    private boolean twoFactorEnabled;
}

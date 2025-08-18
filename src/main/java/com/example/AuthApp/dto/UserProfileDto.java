package com.example.AuthApp.dto;

import com.example.AuthApp.model.Role;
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
    private LocalDate dateOfBirth;
    private Role role;
}

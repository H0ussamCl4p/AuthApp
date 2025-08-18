package com.example.AuthApp.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProfileRequest {
    private String username;
    private String phoneNumber;

    private String firstName;
    private String lastName;
    private String region;
    private String department;
    private LocalDate dateOfBirth;
}

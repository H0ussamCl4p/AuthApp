package com.example.AuthApp.vaccination.dto;

import com.example.AuthApp.vaccination.model.Gender;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record PatientUpdateRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        String firstNameAr,
        String lastNameAr,
        @NotNull LocalDate dateOfBirth,
        @NotNull Gender gender,
        String phone,
        @Email String email,
        String address,
        String cin,
        String passport,
        String nationality,
        String country,
        String city
) {}

package com.example.AuthApp.vaccination.dto;

import jakarta.validation.constraints.*;

public record CenterRequest(
        @NotBlank String name,
        String address,
        @NotBlank String city,
        @NotBlank String country,
        String phone,
        @Email String email
) {}

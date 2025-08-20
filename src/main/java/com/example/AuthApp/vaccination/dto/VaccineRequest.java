package com.example.AuthApp.vaccination.dto;

import jakarta.validation.constraints.*;

public record VaccineRequest(
        @NotBlank String name,
        @NotBlank String code,          // unique, e.g. "MMR-001"
        String manufacturer,
        @Min(1) @Max(10) Integer requiredDoses
) {}

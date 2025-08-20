package com.example.AuthApp.vaccination.dto;

import com.example.AuthApp.vaccination.model.VaccinationStatus;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record VaccinationUpdateStatusRequest(
        @NotNull VaccinationStatus status,
        LocalDate administeredDate,
        String notes
) {}

package com.example.AuthApp.vaccination.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record VaccinationAssignRequest(
        @NotNull Long vaccineId,
        @NotNull Long centerId,
        @NotNull @Min(1) Integer doseNumber,
        @NotNull LocalDate scheduledDate,
        String notes
) {}

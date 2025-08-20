package com.example.AuthApp.vaccination.dto;

import com.example.AuthApp.vaccination.model.VaccinationStatus;
import java.time.LocalDate;

public record VaccinationResponse(
        Long id,
        Long patientId,
        String vaccineName,
        Long vaccineId,
        String centerName,
        Long centerId,
        Integer doseNumber,
        VaccinationStatus status,
        LocalDate scheduledDate,
        LocalDate administeredDate,
        String notes
) {}

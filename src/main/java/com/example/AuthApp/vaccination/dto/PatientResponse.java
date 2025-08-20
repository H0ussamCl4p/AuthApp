package com.example.AuthApp.vaccination.dto;

import com.example.AuthApp.vaccination.model.Gender;
import java.time.LocalDate;

public record PatientResponse(
        Long id, String firstName, String lastName, String firstNameAr, String lastNameAr,
        LocalDate dateOfBirth, Gender gender,
        String phone, String email, String address, String cin, String passport,
        String nationality, String country, String city
) {}

package com.example.AuthApp.vaccination.dto;

public record VaccineResponse(
        Long id, String name, String code, String manufacturer, Integer requiredDoses
) {}


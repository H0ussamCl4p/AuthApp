package com.example.AuthApp.vaccination.dto;

public record CenterResponse(
        Long id,
        String name,
        String address,
        String city,
        String country,
        String phone,
        String email
) {}

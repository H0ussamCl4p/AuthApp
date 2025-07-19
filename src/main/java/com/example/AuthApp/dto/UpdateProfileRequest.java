package com.example.AuthApp.dto;

import lombok.Data;

@Data
public class UpdateProfileRequest {
    private String username;
    private String phoneNumber;
}

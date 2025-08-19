package com.example.AuthApp.dto;

import com.example.AuthApp.model.OtpPurpose;

public class ResendOtpRequest {
    private String email;
    private OtpPurpose purpose; // optional; defaults to EMAIL_VERIFICATION

    public String getEmail() { return email == null ? null : email.trim(); }
    public void setEmail(String email) { this.email = email; }

    public OtpPurpose getPurpose() { return purpose; }
    public void setPurpose(OtpPurpose purpose) { this.purpose = purpose; }
}

package com.example.AuthApp.dto;

import com.example.AuthApp.model.Role;
import lombok.Data;

@Data
public class UpdateRoleRequest {
    private Role role;
}

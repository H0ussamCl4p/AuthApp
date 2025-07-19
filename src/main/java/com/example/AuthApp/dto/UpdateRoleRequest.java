package com.example.AuthApp.dto;

import com.example.AuthApp.model.Role;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRoleRequest {
    private Role role;
}

package com.example.AuthApp.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class UserListResponseDto {
    private int totalUsers;
    private int totalUserRoleUsers;
    private List<UserProfileDto> users;
}

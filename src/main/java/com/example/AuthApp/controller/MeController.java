package com.example.AuthApp.controller;

import com.example.AuthApp.dto.UserProfileDto;
import com.example.AuthApp.model.User;
import com.example.AuthApp.service.CustomUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class MeController {

    @GetMapping("/me")
    public UserProfileDto me(Authentication authentication) {
        // 401 if there is no authenticated user
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }

        // Accept either CustomUserDetails or the domain User as principal
        Object p = authentication.getPrincipal();
        User u;
        if (p instanceof CustomUserDetails cud) {
            u = cud.getUser();
        } else if (p instanceof User usr) {
            u = usr;
        } else {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid authentication principal");
        }

        return new UserProfileDto(
                u.getUsername(),
                u.getEmail(),
                u.getPhoneNumber(),
                u.getFirstName(),
                u.getLastName(),
                u.getRegion(),
                u.getDepartment(),
                u.getDateOfBirth(),
                u.getRole(),
                u.isTwoFactorEnabled()
        );
    }
}

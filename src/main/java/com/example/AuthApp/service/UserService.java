package com.example.AuthApp.service;

import com.example.AuthApp.dto.UpdateProfileRequest;
import com.example.AuthApp.dto.UserProfileDto;
import com.example.AuthApp.model.User;
import com.example.AuthApp.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserProfileDto getUserProfile(String email) {
        Optional<User> optionalUser = userRepository.findByEmail(email);

        if (optionalUser.isEmpty()) {
            throw new IllegalArgumentException("User not found");
        }

        User user = optionalUser.get();
        return new UserProfileDto(
                user.getUsername(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getRole() // include role here
        );
    }

    public void updateUserProfile(String email, UpdateProfileRequest request) {
        Optional<User> optionalUser = userRepository.findByEmail(email);

        if (optionalUser.isEmpty()) {
            throw new IllegalArgumentException("User not found");
        }

        User user = optionalUser.get();
        if (request.getUsername() != null && !request.getUsername().isBlank()) {
            user.setUsername(request.getUsername());
        }
        if (request.getPhoneNumber() != null && !request.getPhoneNumber().isBlank()) {
            user.setPhoneNumber(request.getPhoneNumber());
        }
        userRepository.save(user);
    }
}

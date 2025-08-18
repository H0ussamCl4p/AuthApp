package com.example.AuthApp.service;

import com.example.AuthApp.model.User;
import com.example.AuthApp.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        if (identifier == null || identifier.isBlank()) {
            throw new UsernameNotFoundException("User not found");
        }

        String id = identifier.trim();
        Optional<User> userOpt;

        // If it looks like an email, prefer email lookup
        if (id.contains("@")) {
            userOpt = userRepository.findByEmailIgnoreCase(id.toLowerCase());
            if (userOpt.isEmpty()) {
                // Fallback to username just in case the user typed a non-registered email
                userOpt = userRepository.findByUsernameIgnoreCase(id);
            }
        } else {
            // Try username first, then fallback to email
            userOpt = userRepository.findByUsernameIgnoreCase(id);
            if (userOpt.isEmpty()) {
                userOpt = userRepository.findByEmailIgnoreCase(id.toLowerCase());
            }
        }

        User user = userOpt.orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return new CustomUserDetails(user);
    }
}

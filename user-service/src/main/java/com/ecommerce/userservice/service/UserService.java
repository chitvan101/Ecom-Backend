package com.ecommerce.userservice.service;

import com.ecommerce.userservice.dto.*;
import com.ecommerce.userservice.entity.User;
import com.ecommerce.userservice.exception.UserAlreadyExistsException;
import com.ecommerce.userservice.repository.UserRepository;
import com.ecommerce.userservice.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public User register(RegisterRequest req) {
        log.info("Registering new user with email: {}", req.getEmail());
        if (userRepository.existsByEmail(req.getEmail())) {
            log.warn("Registration failed - email already exists: {}", req.getEmail());
            throw new UserAlreadyExistsException("Email already registered: " + req.getEmail());
        }
        User user = User.builder()
                .name(req.getName())
                .email(req.getEmail())
                .password(passwordEncoder.encode(req.getPassword()))
                .phone(req.getPhone())
                .role(User.Role.USER)
                .build();
        User saved = userRepository.save(user);
        log.info("User registered successfully with id: {}", saved.getId());
        return saved;
    }

    public AuthResponse login(LoginRequest req) {
        log.info("Login attempt for email: {}", req.getEmail());
        User user = userRepository.findByEmail(req.getEmail())
                .orElseThrow(() -> {
                    log.warn("Login failed - user not found: {}", req.getEmail());
                    return new RuntimeException("Invalid email or password");
                });
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            log.warn("Login failed - invalid password for: {}", req.getEmail());
            throw new RuntimeException("Invalid email or password");
        }
        String token = jwtUtil.generateToken(user.getEmail(), user.getRole().name());
        log.info("Login successful for user: {}", req.getEmail());
        return new AuthResponse(token, user.getEmail(), user.getName(), user.getRole().name());
    }

    public User findByEmail(String email) {
        log.debug("Fetching user profile for: {}", email);
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public List<User> getAllUsers() {
        log.info("Fetching all users");
        return userRepository.findAll();
    }
}

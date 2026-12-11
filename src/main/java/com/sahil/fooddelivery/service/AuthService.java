package com.sahil.fooddelivery.service;

import com.sahil.fooddelivery.dto.AuthResponse;
import com.sahil.fooddelivery.dto.LoginRequest;
import com.sahil.fooddelivery.dto.RegisterRequest;
import com.sahil.fooddelivery.entity.Role;
import com.sahil.fooddelivery.entity.User;
import com.sahil.fooddelivery.exception.BadRequestException;
import com.sahil.fooddelivery.repository.UserRepository;
import com.sahil.fooddelivery.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BadRequestException("An account with this email already exists");
        }
        Role role = resolveRole(request.role());
        User user = new User(
                request.name(),
                request.email(),
                passwordEncoder.encode(request.password()),
                role
        );
        userRepository.save(user);
        String token = jwtService.generateToken(user.getEmail(), user.getRole().name());
        return new AuthResponse(token, user.getEmail(), user.getRole().name());
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BadRequestException("Invalid email or password"));
        String token = jwtService.generateToken(user.getEmail(), user.getRole().name());
        return new AuthResponse(token, user.getEmail(), user.getRole().name());
    }

    private Role resolveRole(String requested) {
        if (requested == null || requested.isBlank()) {
            return Role.CUSTOMER;
        }
        Role role;
        try {
            role = Role.valueOf(requested.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Unknown role: " + requested);
        }
        if (role == Role.ADMIN) {
            throw new BadRequestException("ADMIN accounts cannot be self-registered");
        }
        return role;
    }
}

package com.voting.service;

import com.voting.dto.auth.AuthResponse;
import com.voting.dto.auth.LoginRequest;
import com.voting.dto.auth.RegisterRequest;
import com.voting.exception.ConflictException;
import com.voting.model.AppUser;
import com.voting.repository.AppUserRepository;
import com.voting.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedUsername = request.username().trim().toLowerCase(Locale.ROOT);
        if (appUserRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new ConflictException("Username '" + normalizedUsername + "' is already registered");
        }

        AppUser user = new AppUser(
                normalizedUsername,
                passwordEncoder.encode(request.password()),
                "USER",
                OffsetDateTime.now(ZoneOffset.UTC)
        );
        AppUser saved = appUserRepository.save(user);
        String token = jwtService.generateToken(saved.getUsername(), saved.getRole());
        return new AuthResponse(token, "Bearer", jwtService.getExpirationSeconds(), saved.getUsername());
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedUsername = request.username().trim().toLowerCase(Locale.ROOT);
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedUsername, request.password())
        );

        AppUser user = appUserRepository.findByUsernameIgnoreCase(normalizedUsername)
                .orElseThrow();
        String token = jwtService.generateToken(user.getUsername(), user.getRole());
        return new AuthResponse(token, "Bearer", jwtService.getExpirationSeconds(), user.getUsername());
    }
}

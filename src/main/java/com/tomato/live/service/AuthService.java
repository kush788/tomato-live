package com.tomato.live.service;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.tomato.live.dto.LoginRequest;
import com.tomato.live.dto.LoginResponse;
import com.tomato.live.entity.AppUser;
import com.tomato.live.repository.AppUserRepository;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final long expirationMs;

    public AuthService(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            @org.springframework.beans.factory.annotation.Value(
                "${jwt.expiration-ms}") long expirationMs) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.expirationMs = expirationMs;
    }

    public LoginResponse login(LoginRequest request) {

        AppUser user = appUserRepository
                .findByRoleAndPhone(request.role(), request.phone())
                .filter(AppUser::getEnabled)
                .orElseThrow(() ->
                    new BadCredentialsException("Invalid credentials"));

        if (!passwordEncoder.matches(
                request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }

        String token = jwtService.generateToken(
                user.getId(), user.getRole());

        return new LoginResponse(
                token,
                "Bearer",
                expirationMs / 1000,
                user.getId(),
                user.getActorId(),
                user.getRole()
        );
    }
}
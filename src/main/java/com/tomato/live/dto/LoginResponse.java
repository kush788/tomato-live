package com.tomato.live.dto;

import java.util.UUID;

public record LoginResponse(
    String accessToken,
    String tokenType,
    long expiresIn,
    UUID userId,
    UUID actorId,
    String role
) {
}
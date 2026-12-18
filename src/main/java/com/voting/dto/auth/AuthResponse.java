package com.voting.dto.auth;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AuthResponse(
        String token,
        @JsonProperty("token_type")
        String tokenType,
        @JsonProperty("expires_in")
        long expiresIn,
        String username
) {
}

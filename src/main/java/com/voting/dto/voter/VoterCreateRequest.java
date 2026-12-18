package com.voting.dto.voter;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VoterCreateRequest(
        @NotBlank(message = "Voter name is required")
        @Size(max = 150, message = "Voter name must not exceed 150 characters")
        String name,

        @NotBlank(message = "Voter email is required")
        @Email(message = "Voter email must be a valid email address")
        @Size(max = 255, message = "Voter email must not exceed 255 characters")
        String email
) {
}

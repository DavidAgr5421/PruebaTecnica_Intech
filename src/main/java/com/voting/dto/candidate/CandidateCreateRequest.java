package com.voting.dto.candidate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CandidateCreateRequest(
        @NotBlank(message = "Candidate name is required")
        @Size(max = 150, message = "Candidate name must not exceed 150 characters")
        String name,

        @Size(max = 150, message = "Party name must not exceed 150 characters")
        String party
) {
}

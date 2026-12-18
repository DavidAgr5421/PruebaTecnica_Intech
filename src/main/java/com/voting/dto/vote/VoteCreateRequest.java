package com.voting.dto.vote;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record VoteCreateRequest(
        @NotNull(message = "voter_id is required")
        @JsonProperty("voter_id")
        Long voterId,

        @NotNull(message = "candidate_id is required")
        @JsonProperty("candidate_id")
        Long candidateId
) {
}

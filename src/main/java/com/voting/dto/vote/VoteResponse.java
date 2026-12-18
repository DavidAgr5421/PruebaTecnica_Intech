package com.voting.dto.vote;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;

public record VoteResponse(
        Long id,
        @JsonProperty("voter_id")
        Long voterId,
        @JsonProperty("candidate_id")
        Long candidateId,
        @JsonProperty("voted_at")
        OffsetDateTime votedAt
) {
}

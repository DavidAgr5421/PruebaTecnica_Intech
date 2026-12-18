package com.voting.dto.voter;

import com.fasterxml.jackson.annotation.JsonProperty;

public record VoterResponse(
        Long id,
        String name,
        String email,
        @JsonProperty("has_voted")
        boolean hasVoted
) {
}

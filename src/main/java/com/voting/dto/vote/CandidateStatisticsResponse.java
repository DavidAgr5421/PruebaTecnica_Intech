package com.voting.dto.vote;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CandidateStatisticsResponse(
        @JsonProperty("candidate_id")
        Long candidateId,
        String name,
        String party,
        int votes,
        double percentage
) {
}

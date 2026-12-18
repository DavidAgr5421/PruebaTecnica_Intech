package com.voting.dto.vote;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record VotingStatisticsResponse(
        @JsonProperty("total_voters_who_voted")
        long totalVotersWhoVoted,
        @JsonProperty("total_votes")
        long totalVotes,
        List<CandidateStatisticsResponse> candidates
) {
}

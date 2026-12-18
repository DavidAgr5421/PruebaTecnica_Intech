package com.voting.dto.candidate;

public record CandidateResponse(
        Long id,
        String name,
        String party,
        int votes
) {
}

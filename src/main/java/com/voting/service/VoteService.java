package com.voting.service;

import com.voting.dto.vote.CandidateStatisticsResponse;
import com.voting.dto.vote.VoteCreateRequest;
import com.voting.dto.vote.VoteResponse;
import com.voting.dto.vote.VotingStatisticsResponse;
import com.voting.exception.ConflictException;
import com.voting.exception.ResourceNotFoundException;
import com.voting.model.Candidate;
import com.voting.model.Vote;
import com.voting.model.Voter;
import com.voting.repository.CandidateRepository;
import com.voting.repository.VoteRepository;
import com.voting.repository.VoterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class VoteService {

    private final VoteRepository voteRepository;
    private final VoterRepository voterRepository;
    private final CandidateRepository candidateRepository;

    public VoteService(
            VoteRepository voteRepository,
            VoterRepository voterRepository,
            CandidateRepository candidateRepository
    ) {
        this.voteRepository = voteRepository;
        this.voterRepository = voterRepository;
        this.candidateRepository = candidateRepository;
    }

    @Transactional
    public VoteResponse castVote(VoteCreateRequest request) {
        Voter voter = voterRepository.findByIdForUpdate(request.voterId())
                .orElseThrow(() -> new ResourceNotFoundException("Voter not found with id: " + request.voterId()));

        if (voter.isHasVoted() || voteRepository.existsByVoterId(voter.getId())) {
            throw new ConflictException("Voter with id " + voter.getId() + " has already voted");
        }

        Candidate candidate = candidateRepository.findByIdForUpdate(request.candidateId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with id: " + request.candidateId()));

        voter.setHasVoted(true);
        candidate.setVotes(candidate.getVotes() + 1);

        Vote vote = new Vote(voter, candidate, OffsetDateTime.now(ZoneOffset.UTC));
        Vote saved = voteRepository.save(vote);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<VoteResponse> findAll() {
        return voteRepository.findAllWithDetails().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public VotingStatisticsResponse getStatistics() {
        List<Candidate> candidates = candidateRepository.findAllByOrderByVotesDescNameAsc();
        long totalVotes = voteRepository.count();
        long totalVotersWhoVoted = voterRepository.countByHasVotedTrue();

        List<CandidateStatisticsResponse> candidateStats = candidates.stream()
                .map(c -> new CandidateStatisticsResponse(
                        c.getId(),
                        c.getName(),
                        c.getParty(),
                        c.getVotes(),
                        calculatePercentage(c.getVotes(), totalVotes)
                ))
                .toList();

        return new VotingStatisticsResponse(totalVotersWhoVoted, totalVotes, candidateStats);
    }

    private double calculatePercentage(int candidateVotes, long totalVotes) {
        if (totalVotes == 0) {
            return 0.0;
        }
        return BigDecimal.valueOf(candidateVotes)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalVotes), 2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private VoteResponse toResponse(Vote vote) {
        return new VoteResponse(
                vote.getId(),
                vote.getVoter().getId(),
                vote.getCandidate().getId(),
                vote.getVotedAt()
        );
    }
}

package com.voting.service;

import com.voting.dto.common.PageResponse;
import com.voting.dto.voter.VoterCreateRequest;
import com.voting.dto.voter.VoterResponse;
import com.voting.exception.ConflictException;
import com.voting.exception.ResourceNotFoundException;
import com.voting.model.Voter;
import com.voting.repository.CandidateRepository;
import com.voting.repository.VoteRepository;
import com.voting.repository.VoterRepository;
import com.voting.repository.spec.VoterSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class VoterService {

    private final VoterRepository voterRepository;
    private final CandidateRepository candidateRepository;
    private final VoteRepository voteRepository;

    public VoterService(
            VoterRepository voterRepository,
            CandidateRepository candidateRepository,
            VoteRepository voteRepository
    ) {
        this.voterRepository = voterRepository;
        this.candidateRepository = candidateRepository;
        this.voteRepository = voteRepository;
    }

    @Transactional
    public VoterResponse create(VoterCreateRequest request) {
        String normalizedName = request.name().trim();
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);

        if (voterRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("A voter with email '" + normalizedEmail + "' already exists");
        }
        if (candidateRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new ConflictException("'" + normalizedName + "' is already registered as a candidate and cannot be a voter");
        }

        Voter saved = voterRepository.save(new Voter(normalizedName, normalizedEmail));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<VoterResponse> findAll(String name, String email, Boolean hasVoted, Pageable pageable) {
        Page<VoterResponse> page = voterRepository
                .findAll(VoterSpecifications.withFilters(name, email, hasVoted), pageable)
                .map(this::toResponse);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public VoterResponse findById(Long id) {
        Voter voter = voterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Voter not found with id: " + id));
        return toResponse(voter);
    }

    @Transactional
    public void delete(Long id) {
        Voter voter = voterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Voter not found with id: " + id));
        if (voter.isHasVoted() || voteRepository.existsByVoterId(id)) {
            throw new ConflictException("Cannot delete voter with id " + id + " because they have already cast a vote");
        }
        voterRepository.delete(voter);
    }

    private VoterResponse toResponse(Voter voter) {
        return new VoterResponse(voter.getId(), voter.getName(), voter.getEmail(), voter.isHasVoted());
    }
}

package com.voting.service;

import com.voting.dto.candidate.CandidateCreateRequest;
import com.voting.dto.candidate.CandidateResponse;
import com.voting.dto.common.PageResponse;
import com.voting.exception.ConflictException;
import com.voting.exception.ResourceNotFoundException;
import com.voting.model.Candidate;
import com.voting.repository.CandidateRepository;
import com.voting.repository.VoteRepository;
import com.voting.repository.VoterRepository;
import com.voting.repository.spec.CandidateSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class CandidateService {

    private final CandidateRepository candidateRepository;
    private final VoterRepository voterRepository;
    private final VoteRepository voteRepository;

    public CandidateService(
            CandidateRepository candidateRepository,
            VoterRepository voterRepository,
            VoteRepository voteRepository
    ) {
        this.candidateRepository = candidateRepository;
        this.voterRepository = voterRepository;
        this.voteRepository = voteRepository;
    }

    @Transactional
    public CandidateResponse create(CandidateCreateRequest request) {
        String normalizedName = request.name().trim();
        String normalizedParty = StringUtils.hasText(request.party()) ? request.party().trim() : null;

        if (candidateRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new ConflictException("A candidate with name '" + normalizedName + "' already exists");
        }
        if (voterRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new ConflictException("'" + normalizedName + "' is already registered as a voter and cannot be a candidate");
        }

        Candidate saved = candidateRepository.save(new Candidate(normalizedName, normalizedParty));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<CandidateResponse> findAll(String name, String party, Pageable pageable) {
        Page<CandidateResponse> page = candidateRepository
                .findAll(CandidateSpecifications.withFilters(name, party), pageable)
                .map(this::toResponse);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public CandidateResponse findById(Long id) {
        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with id: " + id));
        return toResponse(candidate);
    }

    @Transactional
    public void delete(Long id) {
        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with id: " + id));
        if (candidate.getVotes() > 0 || voteRepository.existsByCandidateId(id)) {
            throw new ConflictException("Cannot delete candidate with id " + id + " because they already have recorded votes");
        }
        candidateRepository.delete(candidate);
    }

    private CandidateResponse toResponse(Candidate candidate) {
        return new CandidateResponse(candidate.getId(), candidate.getName(), candidate.getParty(), candidate.getVotes());
    }
}

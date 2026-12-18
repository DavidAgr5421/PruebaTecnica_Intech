package com.voting.repository;

import com.voting.model.Vote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface VoteRepository extends JpaRepository<Vote, Long> {

    boolean existsByVoterId(Long voterId);

    boolean existsByCandidateId(Long candidateId);

    @Query("SELECT v FROM Vote v JOIN FETCH v.voter JOIN FETCH v.candidate ORDER BY v.id ASC")
    List<Vote> findAllWithDetails();
}

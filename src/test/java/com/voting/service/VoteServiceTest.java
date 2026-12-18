package com.voting.service;

import com.voting.dto.vote.VotingStatisticsResponse;
import com.voting.model.Candidate;
import com.voting.repository.CandidateRepository;
import com.voting.repository.VoteRepository;
import com.voting.repository.VoterRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VoteServiceTest {

    @Mock
    private VoteRepository voteRepository;

    @Mock
    private VoterRepository voterRepository;

    @Mock
    private CandidateRepository candidateRepository;

    @InjectMocks
    private VoteService voteService;

    @Test
    void getStatisticsWithZeroVotesReturnsZeroPercentages() {
        Candidate c1 = new Candidate("Laura Mendoza", "Alianza Digital");
        c1.setId(1L);
        c1.setVotes(0);

        Candidate c2 = new Candidate("Carlos Paredes", null);
        c2.setId(2L);
        c2.setVotes(0);

        when(candidateRepository.findAllByOrderByVotesDescNameAsc()).thenReturn(List.of(c1, c2));
        when(voteRepository.count()).thenReturn(0L);
        when(voterRepository.countByHasVotedTrue()).thenReturn(0L);

        VotingStatisticsResponse stats = voteService.getStatistics();

        assertThat(stats.totalVotersWhoVoted()).isZero();
        assertThat(stats.totalVotes()).isZero();
        assertThat(stats.candidates()).hasSize(2);
        assertThat(stats.candidates().get(0).percentage()).isEqualTo(0.0);
        assertThat(stats.candidates().get(1).percentage()).isEqualTo(0.0);
    }

    @Test
    void getStatisticsRoundsPercentagesHalfUpToTwoDecimals() {
        Candidate leader = new Candidate("Laura Mendoza", "Alianza Digital");
        leader.setId(1L);
        leader.setVotes(2);

        Candidate runnerUp = new Candidate("Carlos Paredes", "Frente Cívico");
        runnerUp.setId(2L);
        runnerUp.setVotes(1);

        when(candidateRepository.findAllByOrderByVotesDescNameAsc()).thenReturn(List.of(leader, runnerUp));
        when(voteRepository.count()).thenReturn(3L);
        when(voterRepository.countByHasVotedTrue()).thenReturn(3L);

        VotingStatisticsResponse stats = voteService.getStatistics();

        assertThat(stats.totalVotersWhoVoted()).isEqualTo(3L);
        assertThat(stats.totalVotes()).isEqualTo(3L);
        assertThat(stats.candidates().get(0).percentage()).isEqualTo(66.67);
        assertThat(stats.candidates().get(1).percentage()).isEqualTo(33.33);
    }
}

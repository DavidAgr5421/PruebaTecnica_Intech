package com.voting.controller;

import com.voting.dto.vote.VoteCreateRequest;
import com.voting.dto.vote.VoteResponse;
import com.voting.dto.vote.VotingStatisticsResponse;
import com.voting.service.VoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/votes")
@Tag(name = "Votos", description = "Emisión de votos, consulta y estadísticas de votación")
public class VoteController {

    private final VoteService voteService;

    public VoteController(VoteService voteService) {
        this.voteService = voteService;
    }

    @PostMapping
    @Operation(summary = "Emitir un voto único para un votante")
    public ResponseEntity<VoteResponse> castVote(@Valid @RequestBody VoteCreateRequest request) {
        VoteResponse created = voteService.castVote(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Obtener todos los votos emitidos")
    public ResponseEntity<List<VoteResponse>> findAll() {
        return ResponseEntity.ok(voteService.findAll());
    }

    @GetMapping("/statistics")
    @Operation(summary = "Obtener estadísticas de la votación")
    public ResponseEntity<VotingStatisticsResponse> getStatistics() {
        return ResponseEntity.ok(voteService.getStatistics());
    }
}

package com.voting.controller;

import com.voting.dto.candidate.CandidateCreateRequest;
import com.voting.dto.candidate.CandidateResponse;
import com.voting.dto.common.PageResponse;
import com.voting.service.CandidateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/candidates")
@Tag(name = "Candidatos", description = "Gestión de candidatos registrados")
public class CandidateController {

    private final CandidateService candidateService;

    public CandidateController(CandidateService candidateService) {
        this.candidateService = candidateService;
    }

    @PostMapping
    @Operation(summary = "Registrar un nuevo candidato")
    public ResponseEntity<CandidateResponse> create(@Valid @RequestBody CandidateCreateRequest request) {
        CandidateResponse created = candidateService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Obtener la lista paginada y filtrada de candidatos")
    public ResponseEntity<PageResponse<CandidateResponse>> findAll(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String party,
            @ParameterObject
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC)
            Pageable pageable
    ) {
        return ResponseEntity.ok(candidateService.findAll(name, party, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener detalles de un candidato por ID")
    public ResponseEntity<CandidateResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(candidateService.findById(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un candidato por ID")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        candidateService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

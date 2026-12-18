package com.voting.controller;

import com.voting.dto.common.PageResponse;
import com.voting.dto.voter.VoterCreateRequest;
import com.voting.dto.voter.VoterResponse;
import com.voting.service.VoterService;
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
@RequestMapping("/voters")
@Tag(name = "Votantes", description = "Gestión de votantes registrados")
public class VoterController {

    private final VoterService voterService;

    public VoterController(VoterService voterService) {
        this.voterService = voterService;
    }

    @PostMapping
    @Operation(summary = "Registrar un nuevo votante")
    public ResponseEntity<VoterResponse> create(@Valid @RequestBody VoterCreateRequest request) {
        VoterResponse created = voterService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Obtener la lista paginada y filtrada de votantes")
    public ResponseEntity<PageResponse<VoterResponse>> findAll(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String email,
            @RequestParam(name = "has_voted", required = false) Boolean hasVoted,
            @ParameterObject
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC)
            Pageable pageable
    ) {
        return ResponseEntity.ok(voterService.findAll(name, email, hasVoted, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener detalles de un votante por ID")
    public ResponseEntity<VoterResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(voterService.findById(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un votante por ID")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        voterService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

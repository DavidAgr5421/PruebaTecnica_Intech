package com.voting;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.voting.repository.AppUserRepository;
import com.voting.repository.CandidateRepository;
import com.voting.repository.VoteRepository;
import com.voting.repository.VoterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VotingSystemIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private VoteRepository voteRepository;

    @Autowired
    private VoterRepository voterRepository;

    @Autowired
    private CandidateRepository candidateRepository;

    @Autowired
    private AppUserRepository appUserRepository;

    private String jwtToken;

    @BeforeEach
    void setUp() throws Exception {
        voteRepository.deleteAll();
        voterRepository.deleteAll();
        candidateRepository.deleteAll();
        appUserRepository.findAll().stream()
                .filter(u -> !"admin".equalsIgnoreCase(u.getUsername()))
                .forEach(appUserRepository::delete);

        jwtToken = loginAndGetToken("admin", "admin123");
    }

    @Test
    void protectedEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/voters"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/voters")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ana\",\"email\":\"ana@example.com\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/votes/statistics"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authRegisterLoginAndRejectDuplicatesOrBadPassword() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"operador1\",\"password\":\"secreto123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.token_type").value("Bearer"))
                .andExpect(jsonPath("$.username").value("operador1"));

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"operador1\",\"password\":\"secreto123\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"operador1\",\"password\":\"wrongpass\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"operador1\",\"password\":\"secreto123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void voterCrudValidationFilteringAndPagination() throws Exception {
        // Validation errors (400)
        mockMvc.perform(post("/voters")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \",\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.name").exists())
                .andExpect(jsonPath("$.details.email").exists());

        // Create voters (201 + Location)
        long anaId = createVoter("Ana Torres", "ana.torres@example.com");
        createVoter("Bruno Díaz", "bruno.diaz@example.com");
        createVoter("Carla Gómez", "carla.gomez@example.com");

        // Duplicate email (409)
        mockMvc.perform(post("/voters")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Otra Ana\",\"email\":\"ANA.TORRES@example.com\"}"))
                .andExpect(status().isConflict());

        // Get by ID (200 & 404)
        mockMvc.perform(get("/voters/{id}", anaId)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ana Torres"))
                .andExpect(jsonPath("$.email").value("ana.torres@example.com"))
                .andExpect(jsonPath("$.has_voted").value(false));

        mockMvc.perform(get("/voters/{id}", 99999)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNotFound());

        // Filter by name
        mockMvc.perform(get("/voters")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("name", "bruno"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].email").value("bruno.diaz@example.com"));

        // Filter by has_voted=false & pagination
        mockMvc.perform(get("/voters")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("has_voted", "false")
                        .param("page", "0")
                        .param("size", "2")
                        .param("sort", "id,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.total_elements").value(3))
                .andExpect(jsonPath("$.total_pages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        // Delete voter (204 & 404)
        mockMvc.perform(delete("/voters/{id}", anaId)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/voters/{id}", anaId)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNotFound());
    }

    @Test
    void candidateCrudFilteringAndPagination() throws Exception {
        // Create with and without party
        long c1 = createCandidate("Laura Mendoza", "Alianza Digital");
        long c2 = createCandidate("Mateo Silva", null);
        createCandidate("Sofía Herrera", "Frente Cívico");

        // Duplicate candidate name (409)
        mockMvc.perform(post("/candidates")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"laura mendoza\",\"party\":\"Otro\"}"))
                .andExpect(status().isConflict());

        // Get by ID (200 & 404)
        mockMvc.perform(get("/candidates/{id}", c2)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mateo Silva"))
                .andExpect(jsonPath("$.party").value(nullValue()))
                .andExpect(jsonPath("$.votes").value(0));

        mockMvc.perform(get("/candidates/{id}", 99999)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNotFound());

        // Filter by party
        mockMvc.perform(get("/candidates")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("party", "alianza"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Laura Mendoza"));

        // Pagination
        mockMvc.perform(get("/candidates")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("page", "1")
                        .param("size", "2")
                        .param("sort", "id,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.total_elements").value(3))
                .andExpect(jsonPath("$.last").value(true));

        // Delete candidate (204 & 404)
        mockMvc.perform(delete("/candidates/{id}", c1)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/candidates/{id}", c1)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNotFound());
    }

    @Test
    void crossRoleConstraintPreventsVoterFromBecomingCandidateAndViceVersa() throws Exception {
        createVoter("Elena Rojas", "elena.rojas@example.com");
        createCandidate("Ricardo Vargas", "Movimiento Verde");

        // Voter cannot register as candidate (case-insensitive)
        mockMvc.perform(post("/candidates")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"elena rojas\",\"party\":\"Partido X\"}"))
                .andExpect(status().isConflict());

        // Candidate cannot register as voter (case-insensitive)
        mockMvc.perform(post("/voters")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"RICARDO VARGAS\",\"email\":\"ricardo@example.com\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void votingFlowEnforcesSingleVoteUpdatesIntegrityAndComputesStatistics() throws Exception {
        long c1 = createCandidate("Laura Mendoza", "Alianza Digital");
        long c2 = createCandidate("Carlos Paredes", "Frente Cívico");
        long c3 = createCandidate("Elena Vargas", "Movimiento Verde");

        // Statistics with 0 votes
        mockMvc.perform(get("/votes/statistics")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total_voters_who_voted").value(0))
                .andExpect(jsonPath("$.total_votes").value(0))
                .andExpect(jsonPath("$.candidates", hasSize(3)))
                .andExpect(jsonPath("$.candidates[0].percentage").value(0.0));

        long v1 = createVoter("Ana Torres", "ana@example.com");
        long v2 = createVoter("Bruno Díaz", "bruno@example.com");
        long v3 = createVoter("Carla Gómez", "carla@example.com");
        long v4 = createVoter("Diego Ruiz", "diego@example.com");

        // Non-existent voter or candidate -> 404
        mockMvc.perform(post("/votes")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"voter_id\":99999,\"candidate_id\":" + c1 + "}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/votes")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"voter_id\":" + v1 + ",\"candidate_id\":99999}"))
                .andExpect(status().isNotFound());

        // Cast 4 votes: c1=2, c2=1, c3=1
        castVote(v1, c1);
        castVote(v2, c1);
        castVote(v3, c2);
        castVote(v4, c3);

        // Verify voter has_voted updated to true
        mockMvc.perform(get("/voters/{id}", v1)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.has_voted").value(true));

        // Verify candidate votes incremented
        mockMvc.perform(get("/candidates/{id}", c1)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.votes").value(2));

        // Duplicate vote by v1 -> 409 and candidate count unchanged
        mockMvc.perform(post("/votes")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"voter_id\":" + v1 + ",\"candidate_id\":" + c2 + "}"))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/candidates/{id}", c2)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.votes").value(1));

        // Cannot delete voter who voted or candidate with votes -> 409
        mockMvc.perform(delete("/voters/{id}", v1)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/candidates/{id}", c1)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isConflict());

        // GET /votes returns all 4 votes
        mockMvc.perform(get("/votes")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));

        // GET /votes/statistics returns sorted results and accurate percentages
        mockMvc.perform(get("/votes/statistics")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total_voters_who_voted").value(4))
                .andExpect(jsonPath("$.total_votes").value(4))
                .andExpect(jsonPath("$.candidates[0].candidate_id").value(c1))
                .andExpect(jsonPath("$.candidates[0].votes").value(2))
                .andExpect(jsonPath("$.candidates[0].percentage").value(50.0))
                .andExpect(jsonPath("$.candidates[1].votes").value(1))
                .andExpect(jsonPath("$.candidates[1].percentage").value(25.0))
                .andExpect(jsonPath("$.candidates[2].votes").value(1))
                .andExpect(jsonPath("$.candidates[2].percentage").value(25.0));
    }

    @Test
    void openApiDocsArePubliclyAccessible() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/voters']").exists())
                .andExpect(jsonPath("$.paths['/candidates']").exists())
                .andExpect(jsonPath("$.paths['/votes']").exists())
                .andExpect(jsonPath("$.paths['/votes/statistics']").exists());
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private long createVoter(String name, String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/voters")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"email\":\"" + email + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("/voters/")))
                .andExpect(jsonPath("$.has_voted").value(false))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createCandidate(String name, String party) throws Exception {
        String body = party == null
                ? "{\"name\":\"" + name + "\"}"
                : "{\"name\":\"" + name + "\",\"party\":\"" + party + "\"}";
        MvcResult result = mockMvc.perform(post("/candidates")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("/candidates/")))
                .andExpect(jsonPath("$.votes").value(0))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private void castVote(long voterId, long candidateId) throws Exception {
        mockMvc.perform(post("/votes")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"voter_id\":" + voterId + ",\"candidate_id\":" + candidateId + "}"))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("/votes/")));
    }

    private String bearer() {
        return "Bearer " + jwtToken;
    }
}

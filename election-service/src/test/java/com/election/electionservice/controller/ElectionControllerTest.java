package com.election.electionservice.controller;

import com.election.electionservice.entity.Candidate;
import com.election.electionservice.entity.Election;
import com.election.electionservice.service.ElectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ElectionControllerTest {

    @Mock
    private ElectionService electionService;

    @InjectMocks
    private ElectionController electionController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testCreateElectionAdmin_Returns201() {
        Election election = new Election(1L, "Senate Election",
                LocalDateTime.now(), LocalDateTime.now().plusDays(2),
                List.of(new Candidate(1L, "Alice"), new Candidate(2L, "Bob")));

        when(electionService.createElection(any(Election.class), eq("ADMIN"))).thenReturn(election);

        ResponseEntity<?> response = electionController.createElection(election, "ADMIN");

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(election, response.getBody());
    }

    @Test
    void testCreateElectionVoterRole_Returns403() {
        Election election = new Election(1L, "Senate Election",
                LocalDateTime.now(), LocalDateTime.now().plusDays(2),
                List.of(new Candidate(1L, "Alice")));

        when(electionService.createElection(any(Election.class), eq("VOTER")))
                .thenThrow(new SecurityException("Access denied: ADMIN role required"));

        ResponseEntity<?> response = electionController.createElection(election, "VOTER");

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals("Access denied: ADMIN role required", response.getBody());
    }

    @Test
    void testCreateElectionNoAuthHeader_Returns401() {
        Election election = new Election(1L, "Senate Election",
                LocalDateTime.now(), LocalDateTime.now().plusDays(2),
                List.of(new Candidate(1L, "Alice")));

        when(electionService.createElection(any(Election.class), eq(null)))
                .thenThrow(new SecurityException("Unauthorized: Missing role claim or auth token"));

        ResponseEntity<?> response = electionController.createElection(election, null);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Unauthorized: Missing role claim or auth token", response.getBody());
    }

    @Test
    void testCreateElectionStartDateAfterEndDate_Returns400() {
        Election election = new Election(1L, "Invalid Date Election",
                LocalDateTime.now().plusDays(5), LocalDateTime.now().plusDays(2),
                List.of(new Candidate(1L, "Alice")));

        when(electionService.createElection(any(Election.class), eq("ADMIN")))
                .thenThrow(new IllegalArgumentException("startDate cannot be after endDate"));

        ResponseEntity<?> response = electionController.createElection(election, "ADMIN");

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("startDate cannot be after endDate", response.getBody());
    }

    @Test
    void testGetAllElections_Returns200ForAuthenticatedRoles() {
        Election e1 = new Election(1L, "Election 1", LocalDateTime.now(), LocalDateTime.now().plusDays(1), List.of());
        when(electionService.getAllElections()).thenReturn(List.of(e1));

        ResponseEntity<List<Election>> response = electionController.getAllElections();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
    }

    @Test
    void testGetElectionByIdValidId_Returns200WithElectionAndCandidates() {
        Candidate c1 = new Candidate(10L, "Candidate 1");
        Candidate c2 = new Candidate(20L, "Candidate 2");
        Election e1 = new Election(1L, "Election 1", LocalDateTime.now(), LocalDateTime.now().plusDays(1), List.of(c1, c2));

        when(electionService.getElectionById(1L)).thenReturn(Optional.of(e1));

        ResponseEntity<?> response = electionController.getElectionById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Election body = (Election) response.getBody();
        assertNotNull(body);
        assertEquals(2, body.getCandidates().size());
    }

    @Test
    void testGetElectionByIdNonexistentId_Returns404NotFound() {
        when(electionService.getElectionById(99L)).thenReturn(Optional.empty());

        ResponseEntity<?> response = electionController.getElectionById(99L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }
}

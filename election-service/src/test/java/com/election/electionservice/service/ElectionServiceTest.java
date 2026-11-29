package com.election.electionservice.service;

import com.election.electionservice.entity.Candidate;
import com.election.electionservice.entity.Election;
import com.election.electionservice.repository.ElectionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ElectionServiceTest {

    @Mock
    private ElectionRepository electionRepository;

    @InjectMocks
    private ElectionService electionService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testCreateElectionAdminSuccess() {
        Election election = new Election(1L, "Presidential Election",
                LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(5),
                List.of(new Candidate(1L, "Alice"), new Candidate(2L, "Bob")));

        when(electionRepository.save(any(Election.class))).thenReturn(election);

        Election created = electionService.createElection(election, "ADMIN");

        assertNotNull(created);
        assertEquals("Presidential Election", created.getTitle());
        assertEquals(2, created.getCandidates().size());
        verify(electionRepository, times(1)).save(election);
    }

    @Test
    void testCreateElectionNonAdminForbidden() {
        Election election = new Election(1L, "Presidential Election",
                LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(5),
                List.of(new Candidate(1L, "Alice")));

        SecurityException exception = assertThrows(SecurityException.class, () -> {
            electionService.createElection(election, "VOTER");
        });

        assertEquals("Access denied: ADMIN role required", exception.getMessage());
        verify(electionRepository, never()).save(any());
    }

    @Test
    void testGetAllElections() {
        Election e1 = new Election(1L, "Election 1", LocalDateTime.now(), LocalDateTime.now().plusDays(1), List.of());
        Election e2 = new Election(2L, "Election 2", LocalDateTime.now(), LocalDateTime.now().plusDays(1), List.of());

        when(electionRepository.findAll()).thenReturn(List.of(e1, e2));

        List<Election> result = electionService.getAllElections();

        assertEquals(2, result.size());
        verify(electionRepository, times(1)).findAll();
    }

    @Test
    void testGetElectionById() {
        Election e1 = new Election(1L, "Election 1", LocalDateTime.now(), LocalDateTime.now().plusDays(1), List.of());

        when(electionRepository.findById(1L)).thenReturn(Optional.of(e1));

        Optional<Election> result = electionService.getElectionById(1L);

        assertTrue(result.isPresent());
        assertEquals("Election 1", result.get().getTitle());
    }

    @Test
    void testIsActiveCheck() {
        Election activeElection = new Election(1L, "Active",
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(1), List.of());
        assertTrue(activeElection.isActive());

        Election expiredElection = new Election(2L, "Expired",
                LocalDateTime.now().minusDays(5), LocalDateTime.now().minusDays(1), List.of());
        assertFalse(expiredElection.isActive());

        Election futureElection = new Election(3L, "Future",
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(5), List.of());
        assertFalse(futureElection.isActive());
    }
}

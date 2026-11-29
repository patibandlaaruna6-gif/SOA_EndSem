package com.election.votingservice.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.election.votingservice.dto.VoteRequest;
import com.election.votingservice.exception.DuplicateVoteException;
import com.election.votingservice.exception.ElectionInactiveException;
import com.election.votingservice.service.VotingService;

class VotingControllerTest {

    @Mock
    private VotingService votingService;

    @InjectMocks
    private VotingController votingController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testCastVoteSuccessReturns200() {
        VoteRequest request = new VoteRequest(10L, 5L);

        ResponseEntity<?> response = votingController.castVote(request, "1");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().toString().contains("Vote cast successfully"));
        verify(votingService).castVote(eq(1L), eq(request));
    }

    @Test
    void testCastVoteIgnoresForgedBodyUserId() {
        // Request body contains forged userId 999L, but X-User-Id header contains authenticated userId 1L
        VoteRequest request = new VoteRequest(999L, 10L, 5L);

        ResponseEntity<?> response = votingController.castVote(request, "1");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        // Verify votingService was called with authenticated userId 1L, NOT forged 999L
        verify(votingService).castVote(eq(1L), eq(request));
    }

    @Test
    void testCastVoteMissingUserIdHeaderReturns401() {
        VoteRequest request = new VoteRequest(10L, 5L);

        ResponseEntity<?> response = votingController.castVote(request, null);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Missing authenticated user identity", response.getBody());
    }

    @Test
    void testCastVoteDuplicateReturns409Conflict() {
        VoteRequest request = new VoteRequest(10L, 5L);

        doThrow(new DuplicateVoteException("User has already voted in this election"))
                .when(votingService).castVote(eq(1L), any());

        ResponseEntity<?> response = votingController.castVote(request, "1");

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("User has already voted in this election", response.getBody());
    }

    @Test
    void testCastVoteInactiveElectionReturns400BadRequest() {
        VoteRequest request = new VoteRequest(10L, 5L);

        doThrow(new ElectionInactiveException("Election is not currently active or does not exist"))
                .when(votingService).castVote(eq(1L), any());

        ResponseEntity<?> response = votingController.castVote(request, "1");

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Election is not currently active or does not exist", response.getBody());
    }
}

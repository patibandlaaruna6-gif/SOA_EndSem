package com.election.resultservice.controller;

import com.election.resultservice.dto.UpdateResultRequest;
import com.election.resultservice.entity.Result;
import com.election.resultservice.service.ResultService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class ResultControllerTest {

    @Mock
    private ResultService resultService;

    @InjectMocks
    private ResultController resultController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testUpdateResultHappyPath_FirstUpdate_Returns200WithVoteCount1() {
        UpdateResultRequest request = new UpdateResultRequest(1L, 5L);
        Result expected = new Result(1L, 1L, 5L, 1L);

        when(resultService.updateResult(1L, 5L)).thenReturn(expected);

        ResponseEntity<?> response = resultController.updateResult(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Result body = (Result) response.getBody();
        assertNotNull(body);
        assertEquals(1L, body.getVoteCount());
    }

    @Test
    void testUpdateResultSecondUpdate_IncrementsVoteCountTo2() {
        UpdateResultRequest request = new UpdateResultRequest(1L, 5L);
        Result expected = new Result(1L, 1L, 5L, 2L);

        when(resultService.updateResult(1L, 5L)).thenReturn(expected);

        ResponseEntity<?> response = resultController.updateResult(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Result body = (Result) response.getBody();
        assertNotNull(body);
        assertEquals(2L, body.getVoteCount());
    }

    @Test
    void testGetResultsByElectionId_AdminHappyPath_Returns200WithTallies() {
        Result r1 = new Result(1L, 1L, 5L, 10L);
        when(resultService.getResultsByElectionId(1L, "ADMIN")).thenReturn(List.of(r1));

        ResponseEntity<?> response = resultController.getResultsByElectionId(1L, "ADMIN");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(List.of(r1), response.getBody());
    }

    @Test
    void testGetResultsByElectionId_VoterRole_Returns403Forbidden() {
        when(resultService.getResultsByElectionId(eq(1L), eq("VOTER")))
                .thenThrow(new SecurityException("Access denied: ADMIN role required to view election results"));

        ResponseEntity<?> response = resultController.getResultsByElectionId(1L, "VOTER");

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals("Access denied: ADMIN role required to view election results", response.getBody());
    }

    @Test
    void testGetResultsByElectionId_ZeroVotesCast_Returns200EmptyTallies() {
        when(resultService.getResultsByElectionId(99L, "ADMIN")).thenReturn(Collections.emptyList());

        ResponseEntity<?> response = resultController.getResultsByElectionId(99L, "ADMIN");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<?> body = (List<?>) response.getBody();
        assertNotNull(body);
        assertEquals(0, body.size());
    }
}

package com.election.resultservice.service;

import com.election.resultservice.entity.Result;
import com.election.resultservice.repository.ResultRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ResultServiceConcurrencyTest {

    @Mock
    private ResultRepository resultRepository;

    @InjectMocks
    private ResultService resultService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetResultsNonAdminForbidden() {
        SecurityException ex = assertThrows(SecurityException.class, () -> {
            resultService.getResultsByElectionId(1L, "VOTER");
        });
        assertEquals("Access denied: ADMIN role required to view election results", ex.getMessage());
    }

    @Test
    void testGetResultsAdminSuccess() {
        Result r = new Result(1L, 1L, 2L, 5L);
        when(resultRepository.findByElectionId(1L)).thenReturn(List.of(r));

        List<Result> results = resultService.getResultsByElectionId(1L, "ADMIN");
        assertEquals(1, results.size());
        assertEquals(5L, results.get(0).getVoteCount());
    }

    @Test
    void testAcceptance_ConcurrencySimultaneousUpdateCallsNoLostUpdates() throws InterruptedException {
        // Prepare shared mock state for atomic counter simulation
        final Long electionId = 100L;
        final Long candidateId = 500L;
        final AtomicLong currentVoteCount = new AtomicLong(0L);

        when(resultRepository.findForUpdateByElectionIdAndCandidateId(electionId, candidateId))
                .thenAnswer(invocation -> {
                    long current = currentVoteCount.get();
                    if (current == 0) {
                        return Optional.empty();
                    } else {
                        return Optional.of(new Result(1L, electionId, candidateId, current));
                    }
                });

        when(resultRepository.save(any(Result.class))).thenAnswer(invocation -> {
            Result r = invocation.getArgument(0);
            currentVoteCount.set(r.getVoteCount());
            return r;
        });

        int numberOfConcurrentThreads = 20;
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfConcurrentThreads);
        CountDownLatch latch = new CountDownLatch(numberOfConcurrentThreads);

        for (int i = 0; i < numberOfConcurrentThreads; i++) {
            executorService.submit(() -> {
                try {
                    resultService.updateResult(electionId, candidateId);
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executorService.shutdown();

        // Verify that exactly 20 updates were counted without lost updates
        assertEquals(numberOfConcurrentThreads, currentVoteCount.get(),
                "Final vote count must equal exact number of concurrent update calls (no lost updates)");
    }
}

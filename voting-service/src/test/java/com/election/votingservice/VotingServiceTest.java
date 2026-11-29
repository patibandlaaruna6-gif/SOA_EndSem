package com.election.votingservice;

import com.election.votingservice.dto.CandidateDTO;
import com.election.votingservice.dto.ElectionDTO;
import com.election.votingservice.dto.VoteRequest;
import com.election.votingservice.entity.Ballot;
import com.election.votingservice.entity.VoterRecord;
import com.election.votingservice.exception.DuplicateVoteException;
import com.election.votingservice.exception.ElectionInactiveException;
import com.election.votingservice.repository.BallotRepository;
import com.election.votingservice.repository.VoterRecordRepository;
import com.election.votingservice.service.VotingService;
import jakarta.persistence.Column;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class VotingServiceTest {

    @Mock
    private VoterRecordRepository voterRecordRepository;

    @Mock
    private BallotRepository ballotRepository;

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private VotingService votingService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        ReflectionTestUtils.setField(votingService, "electionServiceUrl", "http://election-service");
        ReflectionTestUtils.setField(votingService, "resultServiceUrl", "http://result-service");
    }

    @Test
    void testHappyPath_FirstVoteCreatesBothRowsAndIncrementsResult() {
        VoteRequest request = new VoteRequest(1L, 5L);

        ElectionDTO activeElection = new ElectionDTO(
                1L, "General Election", LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(2),
                List.of(new CandidateDTO(5L, "Candidate A"), new CandidateDTO(6L, "Candidate B")));
        when(restTemplate.getForObject(contains("/elections/1"), eq(ElectionDTO.class))).thenReturn(activeElection);
        when(restTemplate.getForObject(contains("/applications/user/"), eq(Map.class))).thenReturn(Map.of("status", "APPROVED"));
        when(voterRecordRepository.existsByUserIdAndElectionId(101L, 1L)).thenReturn(false);

        votingService.castVote(101L, request);

        ArgumentCaptor<VoterRecord> recordCaptor = ArgumentCaptor.forClass(VoterRecord.class);
        verify(voterRecordRepository, times(1)).save(recordCaptor.capture());
        assertEquals(101L, recordCaptor.getValue().getUserId(), "Voter record must be attributed to authenticated userId 101L");
        verify(ballotRepository, times(1)).save(any(Ballot.class));
        verify(restTemplate, times(1)).postForEntity(contains("/results/update"), any(), eq(String.class));
    }

    @Test
    void testCastVote_UnapprovedVoterApplication_ThrowsUnapprovedVoterException() {
        VoteRequest request = new VoteRequest(1L, 5L);

        ElectionDTO activeElection = new ElectionDTO(
                1L, "General Election", LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(2),
                List.of(new CandidateDTO(5L, "Candidate A")));
        when(restTemplate.getForObject(contains("/elections/1"), eq(ElectionDTO.class))).thenReturn(activeElection);
        // Application is PENDING or missing
        when(restTemplate.getForObject(contains("/applications/user/"), eq(Map.class))).thenReturn(Map.of("status", "PENDING"));

        com.election.votingservice.exception.UnapprovedVoterException ex = assertThrows(
                com.election.votingservice.exception.UnapprovedVoterException.class,
                () -> votingService.castVote(101L, request)
        );

        assertEquals("Voter application for this election is not approved", ex.getMessage());
        verify(ballotRepository, never()).save(any());
        verify(voterRecordRepository, never()).save(any());
    }

    @Test
    void testCastVote_IgnoresForgedBodyUserIdAndAttributesToAuthenticatedUser() {
        Long authenticatedUserId = 101L;
        Long forgedBodyUserId = 999L;
        VoteRequest request = new VoteRequest(forgedBodyUserId, 1L, 5L);

        ElectionDTO activeElection = new ElectionDTO(
                1L, "General Election", LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(2),
                List.of(new CandidateDTO(5L, "Candidate A")));
        when(restTemplate.getForObject(contains("/elections/1"), eq(ElectionDTO.class))).thenReturn(activeElection);
        when(restTemplate.getForObject(contains("/applications/user/"), eq(Map.class))).thenReturn(Map.of("status", "APPROVED"));
        when(voterRecordRepository.existsByUserIdAndElectionId(authenticatedUserId, 1L)).thenReturn(false);

        votingService.castVote(authenticatedUserId, request);

        ArgumentCaptor<VoterRecord> captor = ArgumentCaptor.forClass(VoterRecord.class);
        verify(voterRecordRepository).save(captor.capture());
        assertEquals(authenticatedUserId, captor.getValue().getUserId(), "Vote record must be attributed to authenticatedUserId, NOT body userId");
        verify(voterRecordRepository).existsByUserIdAndElectionId(authenticatedUserId, 1L);
        verify(voterRecordRepository, never()).existsByUserIdAndElectionId(forgedBodyUserId, 1L);
    }

    @Test
    void testSecondVoteSameUserSameElection_Returns409AndNoSecondBallotCreated() {
        VoteRequest request = new VoteRequest(1L, 5L);

        ElectionDTO activeElection = new ElectionDTO(
                1L, "General Election", LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(2),
                List.of(new CandidateDTO(5L, "Candidate A")));
        when(restTemplate.getForObject(contains("/elections/1"), eq(ElectionDTO.class))).thenReturn(activeElection);
        when(restTemplate.getForObject(contains("/applications/user/"), eq(Map.class))).thenReturn(Map.of("status", "APPROVED"));
        when(voterRecordRepository.existsByUserIdAndElectionId(101L, 1L)).thenReturn(true);

        assertThrows(DuplicateVoteException.class, () -> votingService.castVote(101L, request));
        verify(ballotRepository, never()).save(any());
    }

    @Test
    void testSameUserDifferentElection_Allowed() {
        VoteRequest request1 = new VoteRequest(1L, 5L);
        VoteRequest request2 = new VoteRequest(2L, 10L);

        ElectionDTO e1 = new ElectionDTO(1L, "E1", LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(2), List.of(new CandidateDTO(5L, "A")));
        ElectionDTO e2 = new ElectionDTO(2L, "E2", LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(2), List.of(new CandidateDTO(10L, "B")));

        when(restTemplate.getForObject(contains("/elections/1"), eq(ElectionDTO.class))).thenReturn(e1);
        when(restTemplate.getForObject(contains("/elections/2"), eq(ElectionDTO.class))).thenReturn(e2);
        when(restTemplate.getForObject(contains("/applications/user/"), eq(Map.class))).thenReturn(Map.of("status", "APPROVED"));
        when(voterRecordRepository.existsByUserIdAndElectionId(101L, 1L)).thenReturn(false);
        when(voterRecordRepository.existsByUserIdAndElectionId(101L, 2L)).thenReturn(false);

        assertDoesNotThrow(() -> votingService.castVote(101L, request1));
        assertDoesNotThrow(() -> votingService.castVote(101L, request2));
        verify(ballotRepository, times(2)).save(any());
    }

    @Test
    void testCandidateIdDoesNotBelongToElection_Throws400() {
        VoteRequest request = new VoteRequest(1L, 999L);

        ElectionDTO activeElection = new ElectionDTO(
                1L, "General Election", LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(2),
                List.of(new CandidateDTO(5L, "Candidate A")));
        when(restTemplate.getForObject(contains("/elections/1"), eq(ElectionDTO.class))).thenReturn(activeElection);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> votingService.castVote(101L, request));
        assertEquals("Candidate does not belong to specified election", ex.getMessage());
        verify(ballotRepository, never()).save(any());
    }

    @Test
    void testElectionInactiveBeforeStartOrAfterEnd_ThrowsException() {
        VoteRequest request = new VoteRequest(1L, 5L);

        ElectionDTO expiredElection = new ElectionDTO(
                1L, "Past Election", LocalDateTime.now().minusDays(5), LocalDateTime.now().minusDays(1));
        when(restTemplate.getForObject(contains("/elections/1"), eq(ElectionDTO.class))).thenReturn(expiredElection);

        assertThrows(ElectionInactiveException.class, () -> votingService.castVote(101L, request));
        verify(voterRecordRepository, never()).save(any());
    }

    @Test
    void testConcurrency_TenSimultaneousVotesSameUserSameElection_ExactlyOneSucceeds() throws InterruptedException {
        VoteRequest request = new VoteRequest(1L, 5L);

        ElectionDTO activeElection = new ElectionDTO(
                1L, "General Election", LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(2),
                List.of(new CandidateDTO(5L, "Candidate A")));
        when(restTemplate.getForObject(contains("/elections/1"), eq(ElectionDTO.class))).thenReturn(activeElection);
        when(restTemplate.getForObject(contains("/applications/user/"), eq(Map.class))).thenReturn(Map.of("status", "APPROVED"));

        Object lock = new Object();
        AtomicInteger alreadyVotedState = new AtomicInteger(0);
        when(voterRecordRepository.existsByUserIdAndElectionId(101L, 1L))
                .thenAnswer(inv -> {
                    synchronized (lock) {
                        return alreadyVotedState.get() > 0;
                    }
                });
        when(voterRecordRepository.save(any(VoterRecord.class)))
                .thenAnswer(inv -> {
                    synchronized (lock) {
                        if (alreadyVotedState.get() > 0) {
                            throw new DuplicateVoteException("User has already voted in this election");
                        }
                        alreadyVotedState.incrementAndGet();
                        return inv.getArgument(0);
                    }
                });

        int threads = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch latch = new CountDownLatch(threads);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);

        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                try {
                    votingService.castVote(101L, request);
                    successCount.incrementAndGet();
                } catch (DuplicateVoteException e) {
                    conflictCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        assertEquals(1, successCount.get(), "Exactly one vote must succeed");
        assertEquals(9, conflictCount.get(), "Remaining 9 parallel attempts must get 409 Conflict");
    }

    @Test
    void testAnonymityCheck_NoSharedIdOrForeignKey() {
        Field[] voterRecordFields = VoterRecord.class.getDeclaredFields();
        Field[] ballotFields = Ballot.class.getDeclaredFields();

        for (Field f : voterRecordFields) {
            assertFalse(f.getName().toLowerCase().contains("candidate") || f.getName().toLowerCase().contains("ballot"),
                    "VoterRecord must not reference candidates or ballots");
        }

        for (Field f : ballotFields) {
            assertFalse(f.getName().toLowerCase().contains("user") || f.getName().toLowerCase().contains("voter"),
                    "Ballot must not reference users or voter records");
        }
    }
}

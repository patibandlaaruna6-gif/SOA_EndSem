package com.election.electionservice.service;

import com.election.electionservice.entity.ApplicationStatus;
import com.election.electionservice.entity.VotingApplication;
import com.election.electionservice.repository.ElectionRepository;
import com.election.electionservice.repository.VotingApplicationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class VotingApplicationServiceTest {

    @Mock
    private VotingApplicationRepository votingApplicationRepository;

    @Mock
    private ElectionRepository electionRepository;

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private VotingApplicationService votingApplicationService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testApplyForElection_VerifiedAccount_Success() {
        when(electionRepository.existsById(100L)).thenReturn(true);
        when(votingApplicationRepository.existsByUserIdAndElectionId(1L, 100L)).thenReturn(false);

        Map<String, Object> userProfile = new HashMap<>();
        userProfile.put("accountStatus", "VERIFIED");
        ResponseEntity<Map> responseEntity = new ResponseEntity<>(userProfile, HttpStatus.OK);

        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(responseEntity);

        VotingApplication app = new VotingApplication(1L, 100L);
        app.setId(10L);
        when(votingApplicationRepository.save(any(VotingApplication.class))).thenReturn(app);

        VotingApplication result = votingApplicationService.applyForElection(100L, 1L);

        assertNotNull(result);
        assertEquals(10L, result.getId());
        assertEquals(ApplicationStatus.PENDING, result.getStatus());
        verify(votingApplicationRepository).save(any(VotingApplication.class));
    }

    @Test
    void testApplyForElection_PendingVerificationAccount_ThrowsSecurityException() {
        when(electionRepository.existsById(100L)).thenReturn(true);

        Map<String, Object> userProfile = new HashMap<>();
        userProfile.put("accountStatus", "PENDING_VERIFICATION");
        ResponseEntity<Map> responseEntity = new ResponseEntity<>(userProfile, HttpStatus.OK);

        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(responseEntity);

        SecurityException exception = assertThrows(SecurityException.class, () -> {
            votingApplicationService.applyForElection(100L, 1L);
        });

        assertTrue(exception.getMessage().contains("Only voters with a VERIFIED account can apply"));
        verify(votingApplicationRepository, never()).save(any());
    }

    @Test
    void testApplyForElection_DuplicateApplication_ThrowsIllegalStateException() {
        when(electionRepository.existsById(100L)).thenReturn(true);

        Map<String, Object> userProfile = new HashMap<>();
        userProfile.put("accountStatus", "VERIFIED");
        ResponseEntity<Map> responseEntity = new ResponseEntity<>(userProfile, HttpStatus.OK);

        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(responseEntity);

        when(votingApplicationRepository.existsByUserIdAndElectionId(1L, 100L)).thenReturn(true);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            votingApplicationService.applyForElection(100L, 1L);
        });

        assertEquals("You have already applied for this election", exception.getMessage());
        verify(votingApplicationRepository, never()).save(any());
    }

    @Test
    void testApproveApplication_AsAdmin_Success() {
        VotingApplication app = new VotingApplication(1L, 100L);
        app.setId(5L);
        app.setStatus(ApplicationStatus.PENDING);

        when(votingApplicationRepository.findById(5L)).thenReturn(Optional.of(app));
        when(votingApplicationRepository.save(any(VotingApplication.class))).thenReturn(app);

        VotingApplication result = votingApplicationService.approveApplication(5L, "ADMIN");

        assertEquals(ApplicationStatus.APPROVED, result.getStatus());
        verify(votingApplicationRepository).save(app);
    }

    @Test
    void testApproveApplication_AsVoter_ThrowsSecurityException() {
        SecurityException exception = assertThrows(SecurityException.class, () -> {
            votingApplicationService.approveApplication(5L, "VOTER");
        });

        assertTrue(exception.getMessage().contains("ADMIN role required"));
        verify(votingApplicationRepository, never()).save(any());
    }
}

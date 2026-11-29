package com.election.electionservice.service;

import com.election.electionservice.entity.ApplicationStatus;
import com.election.electionservice.entity.VotingApplication;
import com.election.electionservice.repository.ElectionRepository;
import com.election.electionservice.repository.VotingApplicationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class VotingApplicationService {

    private final VotingApplicationRepository votingApplicationRepository;
    private final ElectionRepository electionRepository;
    private final RestTemplate restTemplate;

    @Value("${auth.service.url:http://AUTH-SERVICE}")
    private String authServiceUrl;

    public VotingApplicationService(VotingApplicationRepository votingApplicationRepository,
                                    ElectionRepository electionRepository,
                                    RestTemplate restTemplate) {
        this.votingApplicationRepository = votingApplicationRepository;
        this.electionRepository = electionRepository;
        this.restTemplate = restTemplate;
    }

    public VotingApplication applyForElection(Long electionId, Long authenticatedUserId) {
        if (authenticatedUserId == null) {
            throw new SecurityException("Unauthorized: User identity missing");
        }

        if (!electionRepository.existsById(electionId)) {
            throw new IllegalArgumentException("Election not found");
        }

        // Verify voter's KYC accountStatus is VERIFIED
        String accountStatus = fetchUserAccountStatus(authenticatedUserId);
        if (!"VERIFIED".equalsIgnoreCase(accountStatus)) {
            throw new SecurityException("Only voters with a VERIFIED account can apply for elections. Your account status is: " + accountStatus);
        }

        if (votingApplicationRepository.existsByUserIdAndElectionId(authenticatedUserId, electionId)) {
            throw new IllegalStateException("You have already applied for this election");
        }

        VotingApplication application = new VotingApplication(authenticatedUserId, electionId);
        return votingApplicationRepository.save(application);
    }

    public List<VotingApplication> getPendingApplicationsForElection(Long electionId, String role) {
        verifyAdminRole(role);
        return votingApplicationRepository.findByElectionIdAndStatus(electionId, ApplicationStatus.PENDING);
    }

    public VotingApplication approveApplication(Long applicationId, String role) {
        verifyAdminRole(role);
        VotingApplication application = votingApplicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));
        application.setStatus(ApplicationStatus.APPROVED);
        return votingApplicationRepository.save(application);
    }

    public VotingApplication rejectApplication(Long applicationId, String role) {
        verifyAdminRole(role);
        VotingApplication application = votingApplicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));
        application.setStatus(ApplicationStatus.REJECTED);
        return votingApplicationRepository.save(application);
    }

    public Optional<VotingApplication> getApplicationForUserAndElection(Long electionId, Long userId) {
        return votingApplicationRepository.findByUserIdAndElectionId(userId, electionId);
    }

    private void verifyAdminRole(String role) {
        if (role == null || !"ADMIN".equalsIgnoreCase(role.trim())) {
            throw new SecurityException("Access denied: ADMIN role required");
        }
    }

    private String fetchUserAccountStatus(Long userId) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-User-Id", String.valueOf(userId));
            HttpEntity<Void> requestEntity = new HttpEntity<>(headers);

            String url = authServiceUrl + "/auth/me";
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, requestEntity, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Object statusObj = response.getBody().get("accountStatus");
                if (statusObj != null) {
                    return statusObj.toString();
                }
            }
        } catch (Exception e) {
            // Fallthrough or handle service unavailability
        }
        return "PENDING_VERIFICATION";
    }
}

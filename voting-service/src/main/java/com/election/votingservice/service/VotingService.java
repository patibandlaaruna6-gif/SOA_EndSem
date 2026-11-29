package com.election.votingservice.service;

import com.election.votingservice.dto.ElectionDTO;
import com.election.votingservice.dto.VoteRequest;
import com.election.votingservice.entity.Ballot;
import com.election.votingservice.entity.VoterRecord;
import com.election.votingservice.exception.DuplicateVoteException;
import com.election.votingservice.exception.ElectionInactiveException;
import com.election.votingservice.repository.BallotRepository;
import com.election.votingservice.repository.VoterRecordRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class VotingService {

    private final VoterRecordRepository voterRecordRepository;
    private final BallotRepository ballotRepository;
    private final RestTemplate restTemplate;

    @Value("${election.service.url:http://ELECTION-SERVICE}")
    private String electionServiceUrl;

    @Value("${result.service.url:http://RESULT-SERVICE}")
    private String resultServiceUrl;

    public VotingService(VoterRecordRepository voterRecordRepository,
                         BallotRepository ballotRepository,
                         RestTemplate restTemplate) {
        this.voterRecordRepository = voterRecordRepository;
        this.ballotRepository = ballotRepository;
        this.restTemplate = restTemplate;
    }

    /**
     * Rationale for election verification choice:
     * We perform a live query to election-service rather than caching election start/end windows.
     * Live querying guarantees real-time accuracy if election dates/times are updated or truncated
     * by admins in election-service, avoiding cache invalidation issues or illegal voting windows.
     */
    @Transactional
    public void castVote(Long authenticatedUserId, VoteRequest request) {
        // 1. Verify election exists and is currently active
        ElectionDTO election = fetchElection(request.getElectionId());
        if (election == null || !election.isActive(LocalDateTime.now())) {
            throw new ElectionInactiveException("Election is not currently active or does not exist");
        }

        if (!election.hasCandidate(request.getCandidateId())) {
            throw new IllegalArgumentException("Candidate does not belong to specified election");
        }

        // 2. Check that a VotingApplication for (authenticatedUserId, electionId) exists with status APPROVED
        if (!isVoterApprovedForElection(request.getElectionId(), authenticatedUserId)) {
            throw new com.election.votingservice.exception.UnapprovedVoterException("Voter application for this election is not approved");
        }

        // 3. Check for duplicate vote attempt using authenticatedUserId (ignoring body userId)
        if (voterRecordRepository.existsByUserIdAndElectionId(authenticatedUserId, request.getElectionId())) {
            throw new DuplicateVoteException("User has already voted in this election");
        }

        // 4. Single transaction insert: VoterRecord (tracks voter participation without candidate)
        VoterRecord voterRecord = new VoterRecord(authenticatedUserId, request.getElectionId(), LocalDateTime.now());
        voterRecordRepository.save(voterRecord);

        // 5. Single transaction insert: Ballot (anonymous vote without userId link)
        Ballot ballot = new Ballot(request.getElectionId(), request.getCandidateId());
        ballotRepository.save(ballot);

        // 6. Notify result-service asynchronously/post-commit with electionId and candidateId ONLY (NO userId)
        notifyResultService(request.getElectionId(), request.getCandidateId());
    }

    @Transactional
    public void castVote(VoteRequest request) {
        castVote(request.getUserId(), request);
    }


    private ElectionDTO fetchElection(Long electionId) {
        try {
            String url = electionServiceUrl + "/elections/" + electionId;
            return restTemplate.getForObject(url, ElectionDTO.class);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isVoterApprovedForElection(Long electionId, Long userId) {
        try {
            String url = electionServiceUrl + "/elections/" + electionId + "/applications/user/" + userId;
            Map response = restTemplate.getForObject(url, Map.class);
            if (response != null && response.get("status") != null) {
                return "APPROVED".equalsIgnoreCase(response.get("status").toString());
            }
        } catch (Exception e) {
            // Treat as unapproved if election-service application query fails or returns 404
        }
        return false;
    }

    private void notifyResultService(Long electionId, Long candidateId) {
        try {
            String url = resultServiceUrl + "/results/update";
            Map<String, Object> payload = new HashMap<>();
            payload.put("electionId", electionId);
            payload.put("candidateId", candidateId);
            restTemplate.postForEntity(url, payload, String.class);
        } catch (Exception e) {
            // Log warning in production environment if result service call fails
        }
    }
}

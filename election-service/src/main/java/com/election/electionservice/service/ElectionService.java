package com.election.electionservice.service;

import com.election.electionservice.entity.Election;
import com.election.electionservice.repository.ElectionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ElectionService {

    private final ElectionRepository electionRepository;

    public ElectionService(ElectionRepository electionRepository) {
        this.electionRepository = electionRepository;
    }

    public Election createElection(Election election, String role) {
        if (role == null || role.trim().isEmpty()) {
            throw new SecurityException("Unauthorized: Missing role claim or auth token");
        }
        if (!"ADMIN".equalsIgnoreCase(role)) {
            throw new SecurityException("Access denied: ADMIN role required");
        }
        if (election.getStartDate() != null && election.getEndDate() != null && election.getStartDate().isAfter(election.getEndDate())) {
            throw new IllegalArgumentException("startDate cannot be after endDate");
        }
        if (election.getCandidates() != null) {
            long idCounter = 1;
            for (com.election.electionservice.entity.Candidate c : election.getCandidates()) {
                if (c.getCandidateId() == null) {
                    c.setCandidateId(idCounter++);
                }
            }
        }
        return electionRepository.save(election);
    }

    public List<Election> getAllElections() {
        return electionRepository.findAll();
    }

    public Optional<Election> getElectionById(Long id) {
        return electionRepository.findById(id);
    }
}

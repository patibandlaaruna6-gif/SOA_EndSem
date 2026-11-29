package com.election.electionservice.repository;

import com.election.electionservice.entity.ApplicationStatus;
import com.election.electionservice.entity.VotingApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VotingApplicationRepository extends JpaRepository<VotingApplication, Long> {
    Optional<VotingApplication> findByUserIdAndElectionId(Long userId, Long electionId);
    boolean existsByUserIdAndElectionId(Long userId, Long electionId);
    List<VotingApplication> findByElectionIdAndStatus(Long electionId, ApplicationStatus status);
    List<VotingApplication> findByElectionId(Long electionId);
}

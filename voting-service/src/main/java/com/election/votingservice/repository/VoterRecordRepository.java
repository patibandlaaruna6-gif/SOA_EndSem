package com.election.votingservice.repository;

import com.election.votingservice.entity.VoterRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VoterRecordRepository extends JpaRepository<VoterRecord, Long> {
    boolean existsByUserIdAndElectionId(Long userId, Long electionId);
}

package com.election.resultservice.repository;

import com.election.resultservice.entity.Result;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ResultRepository extends JpaRepository<Result, Long> {

    List<Result> findByElectionId(Long electionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Result r WHERE r.electionId = :electionId AND r.candidateId = :candidateId")
    Optional<Result> findForUpdateByElectionIdAndCandidateId(@Param("electionId") Long electionId, @Param("candidateId") Long candidateId);
}

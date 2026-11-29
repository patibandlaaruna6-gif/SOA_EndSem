package com.election.resultservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "results",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"electionId", "candidateId"})
    }
)
public class Result {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long resultId;

    @Column(nullable = false)
    private Long electionId;

    @Column(nullable = false)
    private Long candidateId;

    @Column(nullable = false)
    private Long voteCount = 0L;

    public Result() {
    }

    public Result(Long electionId, Long candidateId, Long voteCount) {
        this.electionId = electionId;
        this.candidateId = candidateId;
        this.voteCount = voteCount;
    }

    public Result(Long resultId, Long electionId, Long candidateId, Long voteCount) {
        this.resultId = resultId;
        this.electionId = electionId;
        this.candidateId = candidateId;
        this.voteCount = voteCount;
    }

    public Long getResultId() {
        return resultId;
    }

    public void setResultId(Long resultId) {
        this.resultId = resultId;
    }

    public Long getElectionId() {
        return electionId;
    }

    public void setElectionId(Long electionId) {
        this.electionId = electionId;
    }

    public Long getCandidateId() {
        return candidateId;
    }

    public void setCandidateId(Long candidateId) {
        this.candidateId = candidateId;
    }

    public Long getVoteCount() {
        return voteCount;
    }

    public void setVoteCount(Long voteCount) {
        this.voteCount = voteCount;
    }
}

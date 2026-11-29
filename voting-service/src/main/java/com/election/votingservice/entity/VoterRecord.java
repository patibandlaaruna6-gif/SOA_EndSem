package com.election.votingservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "voter_records",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"userId", "electionId"})
    }
)
public class VoterRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long voterRecordId;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Long electionId;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    public VoterRecord() {
    }

    public VoterRecord(Long userId, Long electionId, LocalDateTime timestamp) {
        this.userId = userId;
        this.electionId = electionId;
        this.timestamp = timestamp;
    }

    public VoterRecord(Long voterRecordId, Long userId, Long electionId, LocalDateTime timestamp) {
        this.voterRecordId = voterRecordId;
        this.userId = userId;
        this.electionId = electionId;
        this.timestamp = timestamp;
    }

    public Long getVoterRecordId() {
        return voterRecordId;
    }

    public void setVoterRecordId(Long voterRecordId) {
        this.voterRecordId = voterRecordId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getElectionId() {
        return electionId;
    }

    public void setElectionId(Long electionId) {
        this.electionId = electionId;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
